import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { FormBuilder, FormGroup, Validators, AbstractControl, ValidationErrors } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { CollegeService } from '../../services/college.service';

@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.css']
})
export class RegisterComponent implements OnInit {
  registerForm: FormGroup;
  colleges: any[] = [];
  departments: any[] = [];
  roles = [
    { value: 'STUDENT', label: 'Student' },
    { value: 'FACULTY', label: 'Faculty (Department Staff)' },
    { value: 'COLLEGE_ADMIN', label: 'College Admin' },
    { value: 'SUPER_ADMIN', label: 'Super Admin' }
  ];
  submitting = false;
  error = '';
  success = false;
  passwordStrength = 0;
  selectedRole = '';

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private collegeService: CollegeService,
    private router: Router
  ) {
    this.registerForm = this.fb.group({
      username: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(20)]],
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(6)]],
      confirmPassword: ['', [Validators.required]],
      fullName: ['', [Validators.required, Validators.minLength(2)]],
      role: ['', [Validators.required]],
      collegeId: [''],
      departmentId: [''],
      phone: ['', [Validators.pattern('^[0-9]{10}$')]]
    }, {
      validators: this.passwordMatchValidator
    });
  }

  ngOnInit() {
    this.loadColleges();
    
    this.registerForm.get('role')?.valueChanges.subscribe(role => {
      this.selectedRole = role;
      this.updateValidations(role);
      if (role === 'SUPER_ADMIN') {
        this.registerForm.patchValue({ collegeId: null, departmentId: null });
      }
    });

    this.registerForm.get('collegeId')?.valueChanges.subscribe(collegeId => {
      if (collegeId) {
        this.loadDepartments(collegeId);
      } else {
        this.departments = [];
        this.registerForm.patchValue({ departmentId: null });
      }
    });

    this.registerForm.get('password')?.valueChanges.subscribe(password => {
      this.passwordStrength = this.calculatePasswordStrength(password);
    });

    this.registerForm.get('username')?.valueChanges.subscribe(username => {
      if (username && username.length >= 3) {
        this.authService.checkUsername(username).subscribe({
          next: (data: any) => {
            const usernameControl = this.registerForm.get('username');
            if (data.exists) {
              usernameControl?.setErrors({ usernameTaken: true });
            }
          }
        });
      }
    });
  }

  loadColleges() {
    this.collegeService.getColleges().subscribe({
      next: (data) => {
        this.colleges = data;
      },
      error: () => {
        console.error('Error loading colleges');
      }
    });
  }

  loadDepartments(collegeId: number) {
    this.collegeService.getDepartments(collegeId).subscribe({
      next: (data) => {
        this.departments = data;
      },
      error: () => {
        console.error('Error loading departments');
      }
    });
  }

  updateValidations(role: string) {
    const collegeControl = this.registerForm.get('collegeId');
    const deptControl = this.registerForm.get('departmentId');

    collegeControl?.clearValidators();
    deptControl?.clearValidators();

    if (role === 'STUDENT' || role === 'FACULTY' || role === 'COLLEGE_ADMIN') {
      collegeControl?.setValidators([Validators.required]);
    }
    if (role === 'FACULTY') {
      deptControl?.setValidators([Validators.required]);
    }

    collegeControl?.updateValueAndValidity();
    deptControl?.updateValueAndValidity();
  }

  passwordMatchValidator(control: AbstractControl): ValidationErrors | null {
    const password = control.get('password')?.value;
    const confirmPassword = control.get('confirmPassword')?.value;
    if (password && confirmPassword && password !== confirmPassword) {
      return { passwordMismatch: true };
    }
    return null;
  }

  calculatePasswordStrength(password: string): number {
    let strength = 0;
    if (password.length >= 8) strength += 25;
    if (/[a-z]/.test(password)) strength += 25;
    if (/[A-Z]/.test(password)) strength += 25;
    if (/[0-9!@#$%^&*]/.test(password)) strength += 25;
    return strength;
  }

  getPasswordStrengthLabel(): string {
    if (this.passwordStrength === 0) return '';
    if (this.passwordStrength <= 25) return 'Weak';
    if (this.passwordStrength <= 50) return 'Fair';
    if (this.passwordStrength <= 75) return 'Good';
    return 'Strong';
  }

  getPasswordStrengthColor(): string {
    if (this.passwordStrength <= 25) return '#e74c3c';
    if (this.passwordStrength <= 50) return '#f39c12';
    if (this.passwordStrength <= 75) return '#3498db';
    return '#2ecc71';
  }

  getRoleDescription(role: string): string {
    const descriptions: { [key: string]: string } = {
      'STUDENT': 'Raise and track complaints',
      'FACULTY': 'Review and resolve complaints',
      'COLLEGE_ADMIN': 'Manage college and departments',
      'SUPER_ADMIN': 'Manage entire platform'
    };
    return descriptions[role] || '';
  }

  isCollegeRequired(): boolean {
    const role = this.registerForm.get('role')?.value;
    return role === 'STUDENT' || role === 'FACULTY' || role === 'COLLEGE_ADMIN';
  }

  isDepartmentRequired(): boolean {
    return this.registerForm.get('role')?.value === 'FACULTY';
  }

  onSubmit() {
    if (this.registerForm.invalid) {
      this.error = 'Please fill in all required fields correctly';
      return;
    }

    this.submitting = true;
    this.error = '';

    const formData = this.registerForm.value;
    const userData = {
      username: formData.username,
      email: formData.email,
      password: formData.password,
      fullName: formData.fullName,
      role: formData.role,
      collegeId: formData.collegeId || null,
      departmentId: formData.departmentId || null,
      phone: formData.phone || null
    };

    this.authService.register(userData).subscribe({
      next: () => {
        this.submitting = false;
        this.success = true;
        setTimeout(() => {
          this.router.navigate(['/login']);
        }, 3000);
      },
      error: (err) => {
        this.submitting = false;
        if (err.error && err.error.error) {
          this.error = err.error.error;
        } else {
          this.error = 'Registration failed. Please try again.';
        }
      }
    });
  }
}