import {mountLanguage, language, t} from './locale.mjs';
import {bindPageCopy} from './page-copy.mjs';
import {mountRallyDemo} from './landing-interaction.mjs?v=3';
import {landingCopy} from './landing-copy.mjs?v=charts1';

const applyCopy = bindPageCopy(document, landingCopy);
let refreshDemo = () => {};
function render() {
  applyCopy();
  refreshDemo();
  const lang = language();
  for (const link of document.querySelectorAll('[data-imprint]')) link.search = '?lang=' + lang;
  for (const link of document.querySelectorAll('a[href^="/watch-menus"]')) link.href = '/watch-menus?lang=' + (lang === 'de' ? 'de' : 'en');
  const accent = text => {
    const element = document.createElement('em');
    element.textContent = text;
    return element;
  };
  document.getElementById('hero-title').replaceChildren(
    t('Keep ', 'Punkte ', 'Note le ', 'Lleva el '),
    accent(t('score.', 'zählen.', 'score.', 'marcador.')),
    document.createElement('br'),
    t('Keep ', 'Weiter', 'Reste en ', 'Sigue '),
    accent(t('playing.', 'spielen.', 'jeu.', 'jugando.'))
  );
}
mountLanguage(document.querySelector('[data-language-control]'), render, new URLSearchParams(location.search).get('lang'));
render();
refreshDemo = mountRallyDemo();
