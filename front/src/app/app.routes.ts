import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { LoginComponent } from './pages/login/login.component';
import { RegisterComponent } from './pages/register/register.component';
import { ForgotPasswordComponent } from './pages/forgot-password/forgot-password.component';
import { ResetPasswordComponent } from './pages/reset-password/reset-password.component';
import { Oauth2CallbackComponent } from './pages/oauth2-callback/oauth2-callback.component';
import { PostLoginComponent } from './pages/post-login/post-login.component';

/**
 * Application routes.
 *
 * `/dashboard` is the only protected page; the guard only checks that a
 * token exists locally, the backend does the real verification (401).
 */
export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: 'login', title: 'DevGuard Auth — Sign in', component: LoginComponent },
  { path: 'register', title: 'DevGuard Auth — Register', component: RegisterComponent },
  { path: 'forgot-password', title: 'DevGuard Auth — Forgot password', component: ForgotPasswordComponent },
  { path: 'reset-password', title: 'DevGuard Auth — Reset password', component: ResetPasswordComponent },
  { path: 'oauth2/callback', title: 'DevGuard Auth — Google sign-in', component: Oauth2CallbackComponent },
  {
    path: 'post-login',
    title: 'DevGuard Auth — Choose destination',
    component: PostLoginComponent,
    canActivate: [authGuard],
  },
  {
    path: 'dashboard',
    title: 'DevGuard Auth — Dashboard',
    component: DashboardComponent,
    canActivate: [authGuard],
  },
  { path: '**', redirectTo: 'login' },
];
