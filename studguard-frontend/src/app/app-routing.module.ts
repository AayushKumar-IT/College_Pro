import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';

import { HomeComponent } from './components/home/home.component';
import { LoginComponent } from './components/login/login.component';
import { RegisterComponent } from './components/register/register.component';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { ComplaintsComponent } from './components/complaints/complaints.component';
import { ComplaintFormComponent } from './components/complaint-form/complaint-form.component';
import { ComplaintDetailComponent } from './components/complaint-detail/complaint-detail.component';
import { AdminDashboardComponent } from './components/admin-dashboard/admin-dashboard.component';

import { AuthGuard } from './guards/auth.guard';
import { RoleGuard } from './guards/role.guard';

const routes: Routes = [
  {
    path: '',
    component: HomeComponent
  },

  {
    path: 'login',
    component: LoginComponent
  },

  {
    path: 'register',
    component: RegisterComponent
  },

  {
    path: 'dashboard',
    component: DashboardComponent,
    canActivate: [AuthGuard]
  },

  {
    path: 'complaints',
    component: ComplaintsComponent,
    canActivate: [AuthGuard]
  },

  {
    path: 'complaints/new',
    component: ComplaintFormComponent,
    canActivate: [AuthGuard]
  },

  {
    path: 'complaints/:id',
    component: ComplaintDetailComponent,
    canActivate: [AuthGuard]
  },

  {
    path: 'admin',
    component: AdminDashboardComponent,
    canActivate: [AuthGuard, RoleGuard],
    data: {
      roles: ['COLLEGE_ADMIN', 'SUPER_ADMIN']
    }
  },

  {
    path: '**',
    redirectTo: ''
  }
];

@NgModule({
  imports: [
    RouterModule.forRoot(routes)
  ],

  exports: [
    RouterModule
  ]
})
export class AppRoutingModule { }