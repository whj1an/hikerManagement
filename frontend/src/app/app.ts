// SEG3102 Project. Mark Chen, 300354734

import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Navbar } from './layout/navbar';

/** Application layout: navigation bar, the page of the current route, footer. */
@Component({
  selector: 'app-root',
  imports: [RouterOutlet, Navbar],
  template: `
    <app-navbar />
    <main class="page">
      <router-outlet />
    </main>
    <footer class="footer">
      Cairn Hiking Club · Trail data from the National Capital Commission
    </footer>
  `,
})
export class App {}
