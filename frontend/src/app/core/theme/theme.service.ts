import { Injectable, signal } from '@angular/core';

export type Tema = 'light' | 'dark';
const THEME_KEY = 'fineasy_theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  readonly tema = signal<Tema>(this.carregarTema());

  constructor() {
    this.aplicar(this.tema());
  }

  definirTema(novoTema: Tema): void {
    this.tema.set(novoTema);
    localStorage.setItem(THEME_KEY, novoTema);
    this.aplicar(novoTema);
  }

  private aplicar(tema: Tema): void {
    document.documentElement.setAttribute('data-theme', tema);
  }

  private carregarTema(): Tema {
    const salvo = localStorage.getItem(THEME_KEY);
    return salvo === 'dark' ? 'dark' : 'light';
  }
}