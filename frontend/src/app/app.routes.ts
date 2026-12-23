import { Routes } from '@angular/router';
import { adminGuard, authGuard, invitadoGuard } from './core/auth.guard';
import { LoginComponent } from './paginas/login.component';
import { MarcoComponent } from './paginas/marco.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent, canActivate: [invitadoGuard], title: 'Ingresar · Lavadora de Autos' },
  { path: 'registro', canActivate: [invitadoGuard], loadComponent: () => import('./paginas/registro.component').then(m => m.RegistroComponent), title: 'Crear cuenta · Lavadora de Autos' },
  // Módulo nuevo: turnos de la lavadora de autos.
  {
    path: 'turnos',
    canActivate: [authGuard],
    loadComponent: () => import('./lavadora/lavadora-marco.component').then(m => m.LavadoraMarcoComponent),
    children: [
      { path: '', loadComponent: () => import('./lavadora/turnos.component').then(m => m.TurnosComponent), title: 'Turnos · Lavadora de Autos' },
    ],
  },
  // Proyecto base: módulos del cine.
  {
    path: '',
    component: MarcoComponent,
    canActivate: [authGuard],
    children: [
      { path: 'peliculas', loadComponent: () => import('./paginas/peliculas.component').then(m => m.PeliculasComponent), title: 'Cartelera · Cine' },
      { path: 'reservas', loadComponent: () => import('./paginas/reservas.component').then(m => m.ReservasComponent), title: 'Reservas · Cine' },
      { path: 'clientes', loadComponent: () => import('./paginas/clientes.component').then(m => m.ClientesComponent), title: 'Clientes · Cine' },
      { path: 'directores', loadComponent: () => import('./paginas/directores.component').then(m => m.DirectoresComponent), title: 'Directores · Cine' },
      { path: 'carga', loadComponent: () => import('./paginas/carga.component').then(m => m.CargaComponent), title: 'Carga CSV · Cine' },
      { path: 'usuarios', canActivate: [adminGuard], loadComponent: () => import('./paginas/usuarios.component').then(m => m.UsuariosComponent), title: 'Usuarios · Cine' },
      { path: '', pathMatch: 'full', redirectTo: 'turnos' },
    ],
  },
  { path: '**', redirectTo: '' },
];
