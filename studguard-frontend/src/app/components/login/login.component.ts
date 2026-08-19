import { Component } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent {

  collegeId = '';

  password = '';

  error = '';

  loading = false;


  constructor(
    private authService: AuthService,
    private router: Router
  ) {

    if (this.authService.isLoggedIn()) {

      this.router.navigate([
        '/dashboard'
      ]);

    }
  }


  onSubmit(): void {

    if (
      !this.collegeId ||
      !this.password
    ) {

      this.error =
        'Please fill in all fields';

      return;
    }


    this.loading = true;

    this.error = '';


    this.authService
      .login(
        this.collegeId.trim(),
        this.password
      )
      .subscribe({

        next: (res: any) => {

          this.loading = false;

          if (res && (res.role === 'SUPER_ADMIN' || res.role === 'COLLEGE_ADMIN')) {
            this.router.navigate(['/admin']);
          } else {
            this.router.navigate(['/dashboard']);
          }

        },

        error: (err: any) => {

          this.loading = false;

          this.error =
            err.error?.error || 'Invalid College ID / Email or password';

        }

      });
  }
}