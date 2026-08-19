import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import {
  FormBuilder,
  FormGroup,
  Validators,
  AbstractControl,
  ValidationErrors
} from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { CollegeService } from '../../services/college.service';

@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.css']
})
export class RegisterComponent implements OnInit {

  registerForm: FormGroup;

  roles = [
    { value: 'STUDENT',       label: 'Student' },
    { value: 'FACULTY',       label: 'Faculty / Staff' },
    { value: 'COLLEGE_ADMIN', label: 'College Admin' },
    { value: 'SUPER_ADMIN',   label: 'Super Admin' }
  ];

  colleges: any[] = [];
  departments: any[] = [];
  loadingColleges = false;
  loadingDepartments = false;

  showAddDepartment = false;
  newDepartmentName = '';
  addingDepartment = false;
  addDeptError = '';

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
      collegeId:       ['', [Validators.pattern('^[0-9]+$'), Validators.minLength(3)]],
      employeeId:      [''],
      fullName:        ['', [Validators.required, Validators.minLength(2)]],
      email:           ['', [Validators.required, Validators.email]],
      role:            ['', Validators.required],
      collegeName:     [''],
      department:      [''],
      designation:     [''],
      phone:           ['', [Validators.pattern('^[0-9]{10}$')]],
      password:        ['', [Validators.required, Validators.minLength(6)]],
      confirmPassword: ['', Validators.required],
      token:           ['']
    }, { validators: this.passwordMatchValidator });
  }

  ngOnInit(): void {
    this.loadColleges();

    this.registerForm.get('role')?.valueChanges.subscribe(role => {
      this.selectedRole = role;
      this.updateValidations(role);
    });

    this.registerForm.get('password')?.valueChanges.subscribe(password => {
      this.passwordStrength = this.calculatePasswordStrength(password || '');
    });

    this.registerForm.get('collegeName')?.valueChanges.subscribe(name => {
      if (name && (this.selectedRole === 'STUDENT' || this.selectedRole === 'FACULTY')) {
        this.loadDepartments();
      }
    });
  }

  loadColleges(): void {
    this.loadingColleges = true;
    this.collegeService.getColleges().subscribe({
      next: (data) => { this.colleges = data; this.loadingColleges = false; },
      error: () => { this.loadingColleges = false; }
    });
  }

  loadDepartments(): void {
    this.loadingDepartments = true;
    this.collegeService.getDepartments(null).subscribe({
      next: (data) => { this.departments = data; this.loadingDepartments = false; },
      error: () => { this.loadingDepartments = false; }
    });
  }

  onDepartmentSelectChange(event: Event): void {
    const val = (event.target as HTMLSelectElement).value;
    if (val === 'ADD_NEW') {
      this.showAddDepartment = true;
      this.registerForm.get('department')?.setValue('');
      this.addDeptError = '';
    } else {
      this.showAddDepartment = false;
      this.registerForm.get('department')?.setValue(val);
    }
  }

  addDepartment(): void {
    const name = this.newDepartmentName.trim();
    if (!name || name.length < 3) {
      this.addDeptError = 'Department name must be at least 3 characters.';
      return;
    }
    this.addingDepartment = true;
    this.addDeptError = '';

    this.collegeService.addMissingDepartment(name).subscribe({
      next: (dept) => {
        if (!this.departments.some(d => d.id === dept.id)) {
          this.departments.push(dept);
        }
        this.registerForm.get('department')?.setValue(dept.name);
        this.newDepartmentName = '';
        this.showAddDepartment = false;
        this.addingDepartment = false;
      },
      error: (err) => {
        this.addingDepartment = false;
        this.addDeptError = err.status === 409
          ? 'This department already exists.'
          : 'Failed to add department.';
      }
    });
  }

  updateValidations(role: string): void {
    const collegeIdCtrl   = this.registerForm.get('collegeId');
    const collegeNameCtrl = this.registerForm.get('collegeName');
    const departmentCtrl  = this.registerForm.get('department');
    const tokenCtrl       = this.registerForm.get('token');
    const employeeIdCtrl  = this.registerForm.get('employeeId');
    const designationCtrl = this.registerForm.get('designation');

    [collegeIdCtrl, collegeNameCtrl, departmentCtrl, tokenCtrl, employeeIdCtrl, designationCtrl]
      .forEach(c => c?.clearValidators());

    if (role === 'STUDENT' || role === 'FACULTY') {
      collegeIdCtrl?.setValidators([
        Validators.required,
        Validators.pattern('^[0-9]+$'),
        Validators.minLength(3)
      ]);
    }

    if (role === 'STUDENT' || role === 'FACULTY' || role === 'COLLEGE_ADMIN') {
      collegeNameCtrl?.setValidators([Validators.required]);
    }

    if (role === 'STUDENT' || role === 'FACULTY') {
      departmentCtrl?.setValidators([Validators.required]);
    }

    if (role === 'FACULTY' || role === 'COLLEGE_ADMIN') {
      tokenCtrl?.setValidators([Validators.required]);
    }

    if (role === 'FACULTY') {
      employeeIdCtrl?.setValidators([Validators.required]);
      designationCtrl?.setValidators([Validators.required]);
    }

    if (role === 'SUPER_ADMIN') {
      this.registerForm.patchValue(
        { collegeId: '', collegeName: '', department: '', token: '' },
        { emitEvent: false }
      );
    }

    if (role === 'COLLEGE_ADMIN') {
      this.registerForm.patchValue(
        { collegeId: '', department: '' },
        { emitEvent: false }
      );
    }

    [collegeIdCtrl, collegeNameCtrl, departmentCtrl, tokenCtrl, employeeIdCtrl, designationCtrl]
      .forEach(c => c?.updateValueAndValidity());

    if ((role === 'STUDENT' || role === 'FACULTY') && this.departments.length === 0) {
      this.loadDepartments();
    }
  }

  passwordMatchValidator(control: AbstractControl): ValidationErrors | null {
    const pw  = control.get('password')?.value;
    const cpw = control.get('confirmPassword')?.value;
    return pw && cpw && pw !== cpw ? { passwordMismatch: true } : null;
  }

  calculatePasswordStrength(password: string): number {
    let s = 0;
    if (password.length >= 8)           s += 25;
    if (/[a-z]/.test(password))         s += 25;
    if (/[A-Z]/.test(password))         s += 25;
    if (/[0-9!@#$%^&*]/.test(password)) s += 25;
    return s;
  }

  getPasswordStrengthLabel(): string {
    if (this.passwordStrength === 0)  return '';
    if (this.passwordStrength <= 25)  return 'Weak';
    if (this.passwordStrength <= 50)  return 'Fair';
    if (this.passwordStrength <= 75)  return 'Good';
    return 'Strong';
  }

  getPasswordStrengthColor(): string {
    if (this.passwordStrength <= 25)  return '#e74c3c';
    if (this.passwordStrength <= 50)  return '#f39c12';
    if (this.passwordStrength <= 75)  return '#3498db';
    return '#2ecc71';
  }

  getRoleDescription(role: string): string {
    const d: { [k: string]: string } = {
      STUDENT:       'Raise and track complaints',
      FACULTY:       'Review and resolve assigned complaints',
      COLLEGE_ADMIN: 'Manage college complaints and assignments',
      SUPER_ADMIN:   'Manage entire platform'
    };
    return d[role] || '';
  }

  isCollegeIdRequired(): boolean {
    return this.selectedRole === 'STUDENT' || this.selectedRole === 'FACULTY';
  }

  isCollegeNameRequired(): boolean {
    return ['STUDENT', 'FACULTY', 'COLLEGE_ADMIN'].includes(this.selectedRole);
  }

  isDepartmentRequired(): boolean {
    return this.selectedRole === 'FACULTY' || this.selectedRole === 'STUDENT';
  }

  isTokenRequired(): boolean {
    return this.selectedRole === 'FACULTY' || this.selectedRole === 'COLLEGE_ADMIN';
  }

  onSubmit(): void {
    if (this.registerForm.invalid) {
      this.registerForm.markAllAsTouched();
      this.error = 'Please fill in all required fields correctly';
      return;
    }

    this.submitting = true;
    this.error = '';
    this.success = false;

    const f = this.registerForm.value;

    const userData: any = {
      collegeId:   f.collegeId  ? String(f.collegeId).trim() : null,
      employeeId:  f.employeeId ? f.employeeId.trim()         : null,
      email:       f.email.trim(),
      password:    f.password,
      fullName:    f.fullName.trim(),
      role:        f.role,
      collegeName: f.collegeName ? f.collegeName.trim() : null,
      department:  f.department  ? f.department.trim()  : null,
      designation: f.designation ? f.designation.trim() : null,
      phone:       f.phone       ? f.phone.trim()       : null,
      token:       f.token       ? f.token.trim()       : null
    };

    if (f.role === 'SUPER_ADMIN') {
      userData.collegeId   = null;
      userData.collegeName = null;
      userData.department  = null;
      userData.token       = null;
      userData.employeeId  = null;
      userData.designation = null;
    }

    if (f.role === 'COLLEGE_ADMIN') {
      userData.collegeId   = null;
      userData.department  = null;
      userData.employeeId  = null;
      userData.designation = null;
    }

    this.authService.register(userData).subscribe({
      next: () => {
        this.submitting = false;
        this.success = true;
        this.error = '';
        setTimeout(() => this.router.navigate(['/login']), 2000);
      },
      error: (err) => {
        this.submitting = false;
        this.error = err.error?.error || 'Registration failed. Please try again.';
      }
    });
  }
}
