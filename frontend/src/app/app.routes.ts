import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { AuthComponent } from './features/auth/auth.component';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { ExtratoComponent } from './features/extrato/extrato.component';
import { TransferenciasComponent } from './features/transferencias/transferencias.component';
import { DespesasComponent } from './features/despesas/despesas.component';
import { ReceitasComponent } from './features/receitas/receitas.component';
import { CartoesComponent } from './features/cartoes/cartoes.component';
import { CategoriasComponent } from './features/categorias/categorias.component';
import { RecorrenciasComponent } from './features/recorrencias/recorrencias.component';
import { ImportacaoComponent } from './features/importacao/importacao.component';
import { ContaDetalheComponent } from './features/contas/conta-detalhe.component';

export const routes: Routes = [
  { path: 'login', component: AuthComponent },
  { path: '', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'contas/:id', component: ContaDetalheComponent, canActivate: [authGuard] },
  { path: 'extrato', component: ExtratoComponent, canActivate: [authGuard] },
  { path: 'importacao', component: ImportacaoComponent, canActivate: [authGuard] },
  { path: 'transferencias', component: TransferenciasComponent, canActivate: [authGuard] },
  { path: 'despesas', component: DespesasComponent, canActivate: [authGuard] },
  { path: 'receitas', component: ReceitasComponent, canActivate: [authGuard] },
  { path: 'cartoes', component: CartoesComponent, canActivate: [authGuard] },
  { path: 'recorrencias', component: RecorrenciasComponent, canActivate: [authGuard] },
  { path: 'categorias', component: CategoriasComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: '' }
];