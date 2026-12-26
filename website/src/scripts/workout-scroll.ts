/** Runs the workout of the home page: the scroll position is the time. */

interface Panel {
  element: HTMLElement;
  bar: HTMLElement;
  clock: string[];
  face: HTMLElement | null;
  frames: string[];
  image: HTMLImageElement | null;
  loaded: HTMLImageElement[];
  shown: number;
}

const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
const root = document.documentElement;
const header = document.querySelector<HTMLElement>('.site-header');
const bars = [...document.querySelectorAll<HTMLElement>('[data-progress] i')];
const words = (value: string | undefined): string[] => value?.split(' ') ?? [];

const panels: Panel[] = [...document.querySelectorAll<HTMLElement>('[data-panel]')].map((element, index) => ({
  element,
  bar: bars[index],
  clock: words(element.dataset.clock),
  face: element.querySelector<HTMLElement>('[data-clock-face]'),
  frames: words(element.dataset.frames),
  image: element.querySelector<HTMLImageElement>('[data-frame]'),
  loaded: [],
  shown: 0,
}));

const clamp = (value: number): number => Math.min(1, Math.max(0, value));

/** Moves the clock and the phone together. Waits for the frame, so that both show the same time. */
function show(panel: Panel, step: number): void {
  if (step === panel.shown) return;
  if (panel.image) {
    const frame = panel.loaded.at(step);
    if (!frame?.complete || frame.naturalWidth === 0) return;
    panel.image.src = frame.src;
  }
  if (panel.face) panel.face.textContent = panel.clock[step];
  panel.shown = step;
}

function update(): void {
  const headerMiddle = (header?.offsetHeight ?? 0) / 2;
  let current = panels[0];

  for (const panel of panels) {
    const box = panel.element.getBoundingClientRect();
    if (box.top <= headerMiddle) current = panel;
    panel.bar.style.setProperty('--done', String(clamp((headerMiddle - box.top) / box.height)));

    const pinned = box.height - window.innerHeight;
    if (!reducedMotion.matches && panel.clock.length > 1 && pinned > 1) {
      show(panel, Math.min(panel.clock.length - 1, Math.floor(clamp(-box.top / pinned) * panel.clock.length)));
    }
  }

  const style = getComputedStyle(current.element);
  root.style.setProperty('--header-background', style.backgroundColor);
  root.style.setProperty('--header-text', style.color);
}

let waiting = false;
function requestUpdate(): void {
  if (waiting) return;
  waiting = true;
  requestAnimationFrame(() => {
    waiting = false;
    update();
  });
}

if (!reducedMotion.matches) {
  const observer = new IntersectionObserver((entries) => {
    for (const entry of entries) {
      const panel = panels.find(({ element }) => element === entry.target);
      if (!entry.isIntersecting || !panel) continue;
      observer.unobserve(entry.target);
      panel.loaded = panel.frames.map((source) => {
        const image = new Image();
        image.addEventListener('load', requestUpdate);
        image.src = source;
        return image;
      });
    }
  }, { rootMargin: '100% 0px' });
  for (const panel of panels) if (panel.frames.length > 0) observer.observe(panel.element);
}

window.addEventListener('scroll', requestUpdate, { passive: true });
window.addEventListener('resize', requestUpdate);
update();
