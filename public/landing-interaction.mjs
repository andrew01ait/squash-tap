import {t} from './locale.mjs';

const names = ['Alex', 'Sam'];
const rallies = [1, 0, 1];

// Landing-page illustration only. No requests, game session or live region.
export function mountRallyDemo(root = document, env = window) {
  const demo = root.querySelector('.ks-rally-demo');
  const scoreboard = demo?.closest('.live-example');
  const table = scoreboard?.querySelector('table');
  if (!table) return () => {};

  const rows = [...table.tBodies[0].rows];
  const values = rows.map(row => row.cells[2].querySelector('.ks-point-value'));
  const serve = scoreboard.querySelector('.live-preview-serving');
  const button = demo.querySelector('button');
  const reduce = env.matchMedia('(prefers-reduced-motion: reduce)');
  let visible = !env.IntersectionObserver;
  let playing = !reduce.matches && Boolean(env.IntersectionObserver);
  let step = 0;
  let points = [9, 7];
  let serving = 0;
  let timer;

  function render() {
    values.forEach((value, i) => {
      const next = String(points[i]);
      if (value.textContent !== next) value.textContent = next;
    });
    table.setAttribute('aria-label', t('Example score: Alex {0} points, Sam {1} points', 'Beispielstand: Alex {0} Punkte, Sam {1} Punkte', 'Exemple de score : Alex {0} points, Sam {1} points', 'Ejemplo de marcador: Alex {0} puntos, Sam {1} puntos', ...points));
    serve.textContent = t('Serving · {0}', 'Aufschlag · {0}', 'Service · {0}', 'Saque · {0}', names[serving]);
    if (serve.parentNode !== rows[serving].cells[0]) rows[serving].cells[0].append(serve);
    button.textContent = playing
      ? t('Pause demo', 'Demo pausieren', 'Mettre en pause', 'Pausar demo')
      : step === rallies.length
        ? t('Replay demo', 'Demo erneut abspielen', 'Rejouer la démo', 'Repetir demo')
        : t('Play demo', 'Demo abspielen', 'Lancer la démo', 'Reproducir demo');
  }

  function cancel() {
    if (timer !== undefined) env.clearTimeout(timer);
    timer = undefined;
  }

  function schedule() {
    cancel();
    if (!playing || !visible || root.hidden || step === rallies.length) return;
    timer = env.setTimeout(tick, step === 0 ? 1050 : 1600);
  }

  function clearPointHighlight() {
    values.forEach(value => value.classList.remove('ks-point-tick'));
  }

  function tick() {
    if (!playing || !visible || root.hidden) return;
    serving = rallies[step++];
    points[serving]++;
    if (step === rallies.length) playing = false;
    render();
    clearPointHighlight();
    if (!reduce.matches) values[serving].classList.add('ks-point-tick');
    schedule();
  }

  button.addEventListener('click', () => {
    if (!playing && step === rallies.length) {
      points = [9, 7];
      step = 0;
      serving = 0;
      clearPointHighlight();
    }
    playing = !playing;
    render();
    schedule();
  });
  root.addEventListener('visibilitychange', schedule);
  reduce.addEventListener?.('change', () => {
    if (!reduce.matches) return;
    playing = false;
    clearPointHighlight();
    render();
    cancel();
  });

  if (env.IntersectionObserver) {
    // Observe the score itself: a tall card can exceed the mobile viewport.
    const observer = new env.IntersectionObserver(entries => {
      visible = entries[entries.length - 1].intersectionRatio >= 0.6;
      schedule();
    }, {threshold: 0.6});
    observer.observe(table);
  }

  demo.hidden = false;
  render();
  return render;
}
