import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class SaldoSyncService {
  private readonly _versao = signal(0);
  readonly versao = this._versao.asReadonly();

  notificarMudanca(): void {
    this._versao.update((v) => v + 1);
  }
}
