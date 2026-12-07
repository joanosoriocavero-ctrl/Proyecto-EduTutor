import { Component, input } from '@angular/core';

/** Logo de EduTutor: cuatro puntos con los colores de Google y el nombre. */
@Component({
  selector: 'app-logo',
  template: `
    <span class="dots" aria-hidden="true"><i></i><i></i><i></i><i></i></span>
    <span class="name" [style.font-size.px]="size()">EduTutor</span>
  `,
  styles: `
    :host { display: inline-flex; align-items: center; gap: 10px; }
    .dots { display: grid; grid-template-columns: repeat(2, 8px); gap: 3px; }
    .dots i { width: 8px; height: 8px; border-radius: 50%; }
    .dots i:nth-child(1) { background: var(--g-blue); }
    .dots i:nth-child(2) { background: var(--g-red); }
    .dots i:nth-child(3) { background: var(--g-yellow); }
    .dots i:nth-child(4) { background: var(--g-green); }
    .name { font-weight: 600; letter-spacing: -0.02em; color: var(--app-text); }
  `,
})
export class Logo {
  readonly size = input(20);
}
