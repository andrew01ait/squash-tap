#!/usr/bin/env python3
"""Build and validate an unsigned Play bundle from the shared watch sources."""
from pathlib import Path
import argparse, hashlib, json, os, shutil, subprocess, xml.etree.ElementTree as ET, zipfile
from androidx_deps import prepare

ROOT = Path(__file__).resolve().parents[1]
PKG = 'at.andrew.squashtap'
PLAY_PACKAGE = 'at.andrew.squashtap.play'
SITE = 'https://squash-tap-andrew.endruuu.chatgpt.site'
ANDROID = '{http://schemas.android.com/apk/res/android}'
INSTALL_PERMISSIONS = {'android.permission.REQUEST_INSTALL_PACKAGES',
                       'android.permission.UPDATE_PACKAGES_WITHOUT_USER_ACTION'}


def run(args, quiet=False):
    result = subprocess.run([str(a) for a in args], cwd=ROOT, text=True,
                            stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    if result.stdout.strip() and not quiet:
        print(result.stdout.strip(), flush=True)
    if result.returncode:
        if quiet:
            print(result.stdout, flush=True)
        raise RuntimeError('Command failed: ' + str(args[0]))
    return result.stdout


def generated_config(directory, version, code, play):
    config = directory / 'generated/at/andrew/squashtap/BuildConfig.java'
    config.parent.mkdir(parents=True, exist_ok=True)
    config.write_text('package ' + PKG + '; public final class BuildConfig {'
        + 'public static final String VERSION_NAME="' + version + '";'
        + 'public static final int VERSION_CODE=' + str(code) + ';'
        + 'public static final String SITE_URL="' + SITE + '";'
        + 'public static final String RELEASE_URL="' + SITE + '/release.properties";'
        + 'public static final boolean PLAY_DISTRIBUTION=' + str(play).lower() + ';}\n')


def app_sources(play):
    sources = sorted((ROOT / 'android/src').rglob('*.java'))
    if play:
        sources = [p for p in sources if p.name not in ('UpdateClient.java', 'InstallReceiver.java')]
        sources += sorted((ROOT / 'android/play-src').rglob('*.java'))
    return sources


def write_manifest(path, config):
    ET.register_namespace('android', ANDROID[1:-1])
    manifest = ET.parse(ROOT / 'android/AndroidManifest.xml')
    top = manifest.getroot()
    top.set('package', config['packageName'])
    sdk = top.find('uses-sdk')
    sdk.set(ANDROID + 'minSdkVersion', str(config['minSdk']))
    sdk.set(ANDROID + 'targetSdkVersion', str(config['targetSdk']))
    for permission in list(top.findall('uses-permission')):
        if permission.get(ANDROID + 'name') in INSTALL_PERMISSIONS:
            top.remove(permission)
    application = top.find('application')
    application.set(ANDROID + 'theme', '@style/PlayAppTheme')
    for receiver in list(application.findall('receiver')):
        if receiver.get(ANDROID + 'name') == '.InstallReceiver':
            application.remove(receiver)
    for component in (application, *application):
        name = component.get(ANDROID + 'name', '')
        if name.startswith('.'):
            component.set(ANDROID + 'name', PKG + name)
    manifest.write(path, encoding='utf-8', xml_declaration=True)


def retained_state():
    snapshots = {}
    for name in ('release.properties', 'builds.json', 'SHA256SUMS.txt', 'test-results.txt'):
        snapshots[name] = (ROOT / 'public' / name).read_bytes()
    apk_dir = ROOT / 'public/apks'
    if apk_dir.is_dir():
        for release in json.loads(snapshots['builds.json']):
            apk = apk_dir / release['filename']
            if (apk.stat().st_size != release['sizeBytes']
                    or hashlib.sha256(apk.read_bytes()).hexdigest() != release['sha256']):
                raise RuntimeError('Retained APK changed: ' + release['filename'])
    return snapshots


def verify_bundle(bundle, bundletool, config):
    run(['java', '-jar', bundletool, 'validate', '--bundle=' + str(bundle)], quiet=True)
    manifest = ET.fromstring(run(['java', '-jar', bundletool, 'dump', 'manifest',
                                  '--bundle=' + str(bundle)], quiet=True))
    sdk = manifest.find('uses-sdk')
    if (manifest.get('package') != config['packageName']
            or manifest.get(ANDROID + 'versionCode') != str(config['versionCode'])
            or manifest.get(ANDROID + 'versionName') != config['versionName']
            or sdk.get(ANDROID + 'minSdkVersion') != str(config['minSdk'])
            or sdk.get(ANDROID + 'targetSdkVersion') != str(config['targetSdk'])):
        raise RuntimeError('Play bundle identity does not match the release configuration.')
    watch = manifest.find(f"uses-feature[@{ANDROID}name='android.hardware.type.watch']")
    application = manifest.find('application')
    launch = application.find(f"activity[@{ANDROID}name='{PKG}.MainActivity']")
    if (watch is None or watch.get(ANDROID + 'required') != 'true'
            or application.get(ANDROID + 'name') != PKG + '.AppDiagnostics' or launch is None):
        raise RuntimeError('Play bundle is missing the watch feature or app entry points.')
    permissions = {item.get(ANDROID + 'name') for item in manifest.findall('uses-permission')}
    if permissions & INSTALL_PERMISSIONS:
        raise RuntimeError('Play bundle contains installer permissions.')
    with zipfile.ZipFile(bundle) as archive:
        files = archive.namelist()
        if any(name.startswith('base/lib/') and name.endswith('.so') for name in files):
            raise RuntimeError('Unexpected native library in the Play bundle.')
        dex_files = (name for name in files if name.startswith('base/dex/') and name.endswith('.dex'))
        bytecode = b''.join(archive.read(name) for name in dex_files)
        if (b'Landroid/content/pm/PackageInstaller;' in bytecode
                or b'Lat/andrew/squashtap/InstallReceiver;' in bytecode):
            raise RuntimeError('APK installer implementation leaked into the Play bundle.')


def build(skip_tests=False):
    before = retained_state()
    config = json.loads((ROOT / 'play-release.json').read_text())
    if config['packageName'] != PLAY_PACKAGE or config['versionCode'] < 1:
        raise RuntimeError('Invalid Play package or version code.')
    if config['targetSdk'] < 35 or config['minSdk'] != 30:
        raise RuntimeError('Invalid Play SDK configuration.')
    lock = json.loads((ROOT / 'play-build-tools.json').read_text())
    tools = {item['name']: ROOT / item['destination'] for item in lock['tools']}
    aapt = tools['aapt2'] / 'aapt2'
    sdk_tools = tools['build-tools;35.0.0']
    platform = tools['platforms;android-35'] / 'android.jar'
    bundletool = tools['bundletool']
    work = ROOT / 'build/play' / config['versionName']
    if work.exists():
        shutil.rmtree(work)
    work.mkdir(parents=True)
    manifest = work / 'AndroidManifest.xml'
    write_manifest(manifest, config)
    generated_config(work, config['versionName'], config['versionCode'], True)
    libraries, resources, packages = prepare()
    # Reject unhandled JNI assets instead of silently dropping native libraries.
    for item in json.loads((ROOT / 'android-dependencies.json').read_text())['artifacts']:
        path = ROOT / '.local/androidx' / item['group'].replace('.', '/') / item['name'] / item['version'] / (item['name'] + '-' + item['version'] + '.' + item['type'])
        with zipfile.ZipFile(path) as archive:
            if any(name.endswith('.so') for name in archive.namelist()):
                raise RuntimeError('Review JNI/64-bit packaging before using this dependency: ' + item['name'])
    archives = []
    for index, resource in enumerate([*resources, ROOT / 'android/res', ROOT / 'android/play-res']):
        output = work / ('resources-' + str(index) + '.zip')
        run([aapt, 'compile', '--dir', resource, '-o', output], quiet=True)
        archives.append(output)
    def link(destination, proto=False, java=True):
        args = [aapt, 'link', '--auto-add-overlay', '--manifest', manifest,
                '--version-code', str(config['versionCode']), '--version-name', config['versionName'],
                '-I', platform, '--extra-packages', ':'.join(packages), '-o', destination]
        if java:
            args += ['--java', work / 'generated', '--custom-package', PKG]
        if proto:
            args += ['--proto-format']
        for archive in archives:
            args += ['-R', archive]
        run(args, quiet=True)
    link(work / 'unsigned.apk')
    classes = work / 'classes'
    dex = work / 'dex'
    classes.mkdir(); dex.mkdir()
    classpath = os.pathsep.join(str(p) for p in [platform, *libraries])
    run(['java', 'com.sun.tools.javac.Main', '--release', '8', '-classpath', classpath,
         '-d', classes, *app_sources(True), *sorted((work / 'generated').rglob('*.java'))])
    run([sdk_tools / 'd8', '--lib', platform, '--min-api', str(config['minSdk']), '--output', dex,
         *sorted(classes.rglob('*.class')), *libraries], quiet=True)
    proto = work / 'resources-proto.apk'
    link(proto, proto=True, java=False)
    module = work / 'base.zip'
    with zipfile.ZipFile(module, 'w', zipfile.ZIP_DEFLATED) as output, zipfile.ZipFile(proto) as inputs:
        for name in inputs.namelist():
            if name == 'AndroidManifest.xml':
                output.writestr('manifest/AndroidManifest.xml', inputs.read(name))
            elif name == 'resources.pb' or name.startswith('res/'):
                output.writestr(name, inputs.read(name))
        for file in sorted(dex.glob('*.dex')):
            output.write(file, 'dex/' + file.name)
        output.write(ROOT / 'THIRD_PARTY_NOTICES.txt', 'assets/THIRD_PARTY_NOTICES.txt')
    bundle = work / ('KeepScore-' + config['versionName'] + '-unsigned.aab')
    run(['java', '-jar', bundletool, 'build-bundle', '--modules=' + str(module), '--output=' + str(bundle)])
    verify_bundle(bundle, bundletool, config)
    if not skip_tests:
        run(['python3', ROOT / 'scripts/test_ui.py', '--version', 'play/' + config['versionName'], '--play'])
    if retained_state() != before:
        raise RuntimeError('Public release metadata changed during the Play build.')
    report = {'application': 'Keep Score', 'versionName': config['versionName'],
              'versionCode': config['versionCode'], 'targetSdk': config['targetSdk'],
              'packageName': config['packageName'], 'bundleSigned': False, 'bundleValid': True,
              'installerPermissionsAbsent': True, 'installerImplementationAbsent': True,
              'nativeLibraries': 0, 'publicReleaseMetadataUnchanged': True, 'uiTestsRun': not skip_tests,
              'artifacts': {bundle.name: hashlib.sha256(bundle.read_bytes()).hexdigest()}}
    (work / 'validation.json').write_text(json.dumps(report, indent=2) + '\n')
    print(json.dumps(report, indent=2), flush=True)
    return work


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--skip-tests', action='store_true', help='Assemble only; does not establish test acceptance.')
    build(parser.parse_args().skip_tests)
