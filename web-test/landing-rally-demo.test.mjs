import test from 'node:test';
import assert from 'node:assert/strict';
import {mountRallyDemo} from '../public/landing-interaction.mjs';

function testBoard({reduced = false, observe = true} = {}) {
  const timers = new Map();
  let nextTimer = 1;
  let observed;
  let threshold;
  let intersection;
  const value = () => {
    const classes = new Set();
    return {textContent: '', classList: {remove: key => classes.delete(key), add: key => classes.add(key), contains: key => classes.has(key)}};
  };
  const values = [value(), value()];
  const serve = {textContent: '', parentNode: null};
  const rows = values.map(value => ({cells: [{append(item) { item.parentNode = this; }}, {}, {querySelector: () => value}]}));
  const table = {tBodies: [{rows}], setAttribute(_key, value) { this.label = value; }};
  const button = new EventTarget();
  const figure = {querySelector: query => query === 'table' ? table : serve};
  const demo = {hidden: true, closest: () => figure, querySelector: () => button};
  const root = new EventTarget();
  root.querySelector = () => demo;
  const reduce = new EventTarget();
  reduce.matches = reduced;
  const env = {
    matchMedia: () => reduce,
    IntersectionObserver: observe ? class {
      constructor(callback, config) { intersection = callback; threshold = config.threshold; }
      observe(element) { observed = element; }
    } : undefined,
    setTimeout(callback, ms) { const id = nextTimer++; timers.set(id, {callback, ms}); return id; },
    clearTimeout(id) { timers.delete(id); },
  };
  mountRallyDemo(root, env);
  return {
    button, demo, timers, table, serve, observed, threshold, rows,
    setVisible(value) { intersection([{intersectionRatio: value ? 1 : 0}]); },
    setHidden(value) { root.hidden = value; root.dispatchEvent(new Event('visibilitychange')); },
    tap() { button.dispatchEvent(new Event('click')); },
    motionOff() { reduce.matches = true; reduce.dispatchEvent(new Event('change')); },
    score() { return values.map(value => Number(value.textContent)); },
    highlighted() { return values.map((value, i) => value.classList.contains('ks-point-tick') ? i : -1).filter(i => i !== -1); },
    next() {
      const [id, timer] = timers.entries().next().value;
      timers.delete(id);
      timer.callback();
      return timer.ms;
    },
  };
}
test('example advances automatically in view, pauses outside view and finishes once', () => {
  const board = testBoard();
  assert.equal(board.demo.hidden, false);
  assert.equal(board.observed, board.table);
  assert.equal(board.threshold, 0.6);
  assert.deepEqual(board.score(), [9,7]);
  assert.deepEqual(board.highlighted(), []);
  assert.equal(board.timers.size, 0);
  board.setVisible(true);
  assert.equal(board.next(), 1050);
  assert.deepEqual(board.score(), [9,8]);
  assert.deepEqual(board.highlighted(), [1]);
  assert.equal(board.serve.parentNode, board.rows[1].cells[0]);
  board.setHidden(true);
  assert.equal(board.timers.size, 0);
  board.setHidden(false);
  assert.equal(board.timers.size, 1);
  board.setVisible(false);
  assert.equal(board.timers.size, 0);
  board.setVisible(true);
  assert.equal(board.next(), 1600);
  assert.deepEqual(board.score(), [10,8]);
  assert.deepEqual(board.highlighted(), [0]);
  assert.equal(board.next(), 1600);
  assert.deepEqual(board.score(), [10,9]);
  assert.deepEqual(board.highlighted(), [1]);
  assert.match(board.table.label, /Alex 10 points, Sam 9 points/);
  assert.equal(board.timers.size, 0);
  assert.equal(board.button.textContent, 'Replay demo');
  board.tap();
  assert.deepEqual(board.score(), [9,7]);
  assert.deepEqual(board.highlighted(), []);
  assert.equal(board.timers.size, 1);
});
test('pressing pause persists across entering and leaving the viewport', () => {
  const board = testBoard();
  board.setVisible(true);
  board.next();
  board.tap();
  assert.equal(board.button.textContent, 'Play demo');
  board.setVisible(false);
  board.setVisible(true);
  assert.equal(board.timers.size, 0);
  board.tap();
  board.next();
  assert.deepEqual(board.score(), [10,8]);
});
test('reduced motion and no observer both keep the example static until requested', () => {
  const reduced = testBoard({reduced: true});
  reduced.setVisible(true);
  assert.equal(reduced.timers.size, 0);
  reduced.tap();
  reduced.next();
  assert.deepEqual(reduced.score(), [9,8]);
  assert.deepEqual(reduced.highlighted(), []);
  const withoutObserver = testBoard({observe: false});
  assert.equal(withoutObserver.timers.size, 0);
  withoutObserver.tap();
  withoutObserver.next();
  assert.deepEqual(withoutObserver.score(), [9,8]);
  const preferenceChanged = testBoard();
  preferenceChanged.setVisible(true);
  preferenceChanged.next();
  assert.deepEqual(preferenceChanged.highlighted(), [1]);
  preferenceChanged.motionOff();
  assert.deepEqual(preferenceChanged.highlighted(), []);
  assert.equal(preferenceChanged.timers.size, 0);
});
