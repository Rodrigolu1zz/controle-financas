import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { AuthComponent } from './features/auth/auth.component';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { ExtratoComponent } from './features/extrato/extrato.component';
import { TransferenciasComponent } from './features/transferencias/transferencias.component';
import { DespesasComponent } from './features/despesas/despesas.component';
import { ReceitasComponent } from './features/receitas/receitas.component';
import { CartoesComponent } from './features/cartoes/cartoes.component';

export const routes: Routes = [
  { path: 'login', component: AuthComponent },
  { path: '', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'extrato', component: ExtratoComponent, canActivate: [authGuard] },
  { path: 'transferencias', component: TransferenciasComponent, canActivate: [authGuard] },
  { path: 'despesas', component: DespesasComponent, canActivate: [authGuard] },
  { path: 'receitas', component: ReceitasComponent, canActivate: [authGuard] },
  { path: 'cartoes', component: CartoesComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: '' }
];