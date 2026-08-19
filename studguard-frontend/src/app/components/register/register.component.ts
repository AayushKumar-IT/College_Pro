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

@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.css']
})
export class RegisterComponent implements OnInit {

  registerForm: FormGroup;

  roles = [
    {
      value: 'STUDENT',
      label: 'Student'
    },
    {
      value: 'FACULTY',
      label: 'Faculty (Department Staff)'
    },
    {
      value: 'COLLEGE_ADMIN',
      label: 'College Admin'
    },
    {
      value: 'SUPER_ADMIN',
      label: 'Super Admin'
    }
  ];

  submitting = false;
  error = '';
  success = false;

  passwordStrength = 0;

  selectedRole = '';


  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) {

    this.registerForm = this.fb.group({

      /*
       * College ID
       *
       * Used by:
       * STUDENT
       * FACULTY
       * COLLEGE_ADMIN
       *
       * NOT used by SUPER_ADMIN.
       *
       * Example:
       * 2300671
       */
      collegeId: [
        '',
        [
          Validators.pattern('^[0-9]+$'),
          Validators.minLength(3)
        ]
      ],


      /*
       * Full name
       */
      fullName: [
        '',
        [
          Validators.required,
          Validators.minLength(2)
        ]
      ],


      /*
       * Email
       */
      email: [
        '',
        [
          Validators.required,
          Validators.email
        ]
      ],


      /*
       * ONLY DROPDOWN IN THE FORM
       */
      role: [
        '',
        [
          Validators.required
        ]
      ],


      /*
       * Manually typed college name.
       *
       * Not required for SUPER_ADMIN.
       */
      collegeName: [
        ''
      ],


      /*
       * Manually typed department.
       *
       * Required for FACULTY.
       */
      department: [
        ''
      ],


      /*
       * Phone
       */
      phone: [
        '',
        [
          Validators.pattern('^[0-9]{10}$')
        ]
      ],


      /*
       * Password
       */
      password: [
        '',
        [
          Validators.required,
          Validators.minLength(6)
        ]
      ],


      /*
       * Confirm password
       */
      confirmPassword: [
        '',
        [
          Validators.required
        ]
      ],


      /*
       * Registration token.
       *
       * Required for:
       * FACULTY
       * COLLEGE_ADMIN
       *
       * Not required for:
       * STUDENT
       * SUPER_ADMIN
       */
      token: [
        ''
      ]

    }, {
      validators: this.passwordMatchValidator
    });
  }


  ngOnInit(): void {

    /*
     * Watch role changes.
     */
    this.registerForm
      .get('role')
      ?.valueChanges
      .subscribe(role => {

        this.selectedRole = role;

        this.updateValidations(role);

      });


    /*
     * Watch password changes.
     */
    this.registerForm
      .get('password')
      ?.valueChanges
      .subscribe(password => {

        this.passwordStrength =
          this.calculatePasswordStrength(
            password || ''
          );

      });
  }


  /*
   * Dynamically change validation depending
   * on selected role.
   */
  updateValidations(role: string): void {

    const collegeIdControl =
      this.registerForm.get('collegeId');

    const collegeNameControl =
      this.registerForm.get('collegeName');

    const departmentControl =
      this.registerForm.get('department');

    const tokenControl =
      this.registerForm.get('token');


    /*
     * Remove old validators.
     */
    collegeIdControl?.clearValidators();

    collegeNameControl?.clearValidators();

    departmentControl?.clearValidators();

    tokenControl?.clearValidators();


    /*
     * STUDENT and FACULTY
     *
     * require College ID.
     *
     * COLLEGE_ADMIN does NOT use College ID —
     * they manage the college, they don't have
     * a student/faculty numeric ID.
     */
    if (
      role === 'STUDENT' ||
      role === 'FACULTY'
    ) {

      collegeIdControl?.setValidators([
        Validators.required,
        Validators.pattern('^[0-9]+$'),
        Validators.minLength(3)
      ]);
    }


    /*
     * STUDENT, FACULTY and COLLEGE_ADMIN
     *
     * all require College Name.
     */
    if (
      role === 'STUDENT' ||
      role === 'FACULTY' ||
      role === 'COLLEGE_ADMIN'
    ) {
      collegeNameControl?.setValidators([
        Validators.required
      ]);
    }


    /*
     * FACULTY and STUDENT
     *
     * both require Department.
     *
     * COLLEGE_ADMIN does NOT require a
     * specific department — they manage all.
     */
    if (role === 'FACULTY' || role === 'STUDENT') {

      departmentControl?.setValidators([
        Validators.required
      ]);
    }


    /*
     * FACULTY and COLLEGE_ADMIN
     *
     * require registration token.
     */
    if (
      role === 'FACULTY' ||
      role === 'COLLEGE_ADMIN'
    ) {

      tokenControl?.setValidators([
        Validators.required
      ]);
    }


    /*
     * SUPER_ADMIN
     *
     * does NOT require:
     * College ID
     * College Name
     * Department
     * Token
     */


    /*
     * Clear values that should not be
     * submitted for SUPER_ADMIN.
     */
    if (role === 'SUPER_ADMIN') {

      this.registerForm.patchValue({
        collegeId: '',
        collegeName: '',
        department: '',
        token: ''
      }, {
        emitEvent: false
      });

    }

    /*
     * COLLEGE_ADMIN does not use a College ID
     * or a department — clear them.
     */
    if (role === 'COLLEGE_ADMIN') {

      this.registerForm.patchValue({
        collegeId: '',
        department: ''
      }, {
        emitEvent: false
      });

    }


    /*
     * Refresh validation.
     */
    collegeIdControl?.updateValueAndValidity();

    collegeNameControl?.updateValueAndValidity();

    departmentControl?.updateValueAndValidity();

    tokenControl?.updateValueAndValidity();
  }


  /*
   * Password confirmation validator.
   */
  passwordMatchValidator(
    control: AbstractControl
  ): ValidationErrors | null {

    const password =
      control.get('password')?.value;

    const confirmPassword =
      control.get('confirmPassword')?.value;


    if (
      password &&
      confirmPassword &&
      password !== confirmPassword
    ) {

      return {
        passwordMismatch: true
      };
    }


    return null;
  }


  /*
   * Password strength.
   */
  calculatePasswordStrength(
    password: string
  ): number {

    let strength = 0;


    if (password.length >= 8) {
      strength += 25;
    }


    if (/[a-z]/.test(password)) {
      strength += 25;
    }


    if (/[A-Z]/.test(password)) {
      strength += 25;
    }


    if (/[0-9!@#$%^&*]/.test(password)) {
      strength += 25;
    }


    return strength;
  }


  getPasswordStrengthLabel(): string {

    if (this.passwordStrength === 0) {
      return '';
    }


    if (this.passwordStrength <= 25) {
      return 'Weak';
    }


    if (this.passwordStrength <= 50) {
      return 'Fair';
    }


    if (this.passwordStrength <= 75) {
      return 'Good';
    }


    return 'Strong';
  }


  getPasswordStrengthColor(): string {

    if (this.passwordStrength <= 25) {
      return '#e74c3c';
    }


    if (this.passwordStrength <= 50) {
      return '#f39c12';
    }


    if (this.passwordStrength <= 75) {
      return '#3498db';
    }


    return '#2ecc71';
  }


  /*
   * Role descriptions.
   */
  getRoleDescription(
    role: string
  ): string {

    const descriptions: {
      [key: string]: string
    } = {

      STUDENT:
        'Raise and track complaints',

      FACULTY:
        'Review and resolve complaints',

      COLLEGE_ADMIN:
        'Manage college and departments',

      SUPER_ADMIN:
        'Manage entire platform'

    };


    return descriptions[role] || '';
  }


  /*
   * Is College ID required?
   *
   * Only STUDENT and FACULTY use a numeric
   * College ID. College Admin does not.
   */
  isCollegeIdRequired(): boolean {

    const role =
      this.registerForm.get('role')?.value;


    return (
      role === 'STUDENT' ||
      role === 'FACULTY'
    );
  }


  /*
   * Is College Name required?
   */
  isCollegeNameRequired(): boolean {

    const role =
      this.registerForm.get('role')?.value;


    return (
      role === 'STUDENT' ||
      role === 'FACULTY' ||
      role === 'COLLEGE_ADMIN'
    );
  }


  /*
   * Is Department required?
   * Required for both STUDENT and FACULTY.
   */
  isDepartmentRequired(): boolean {

    const role = this.registerForm.get('role')?.value;

    return role === 'FACULTY' || role === 'STUDENT';
  }


  /*
   * Is registration token required?
   */
  isTokenRequired(): boolean {

    const role =
      this.registerForm.get('role')?.value;


    return (
      role === 'FACULTY' ||
      role === 'COLLEGE_ADMIN'
    );
  }


  /*
   * Is Super Admin selected?
   */
  isSuperAdmin(): boolean {

    return (
      this.registerForm.get('role')?.value ===
      'SUPER_ADMIN'
    );
  }


  /*
   * Submit registration.
   */
  onSubmit(): void {

    /*
     * Validate form.
     */
    if (this.registerForm.invalid) {

      this.registerForm.markAllAsTouched();

      this.error =
        'Please fill in all required fields correctly';

      return;
    }


    this.submitting = true;

    this.error = '';

    this.success = false;


    const formData =
      this.registerForm.value;


    /*
     * Build registration request.
     */
    const userData: any = {

      /*
       * For normal users this is their College ID.
       *
       * For SUPER_ADMIN it is null.
       */
      collegeId:
        formData.collegeId
          ? String(formData.collegeId).trim()
          : null,


      email:
        formData.email.trim(),


      password:
        formData.password,


      fullName:
        formData.fullName.trim(),


      role:
        formData.role,


      collegeName:
        formData.collegeName
          ? formData.collegeName.trim()
          : null,


      department:
        formData.department
          ? formData.department.trim()
          : null,


      phone:
        formData.phone
          ? formData.phone.trim()
          : null,


      token:
        formData.token
          ? formData.token.trim()
          : null
    };


    /*
     * SUPER_ADMIN does not have
     * college-related information.
     */
    if (formData.role === 'SUPER_ADMIN') {

      userData.collegeId = null;

      userData.collegeName = null;

      userData.department = null;

      userData.token = null;
    }


    console.log(
      'Registration data:',
      userData
    );


    /*
     * Send to backend.
     */
    this.authService
      .register(userData)
      .subscribe({

        next: () => {

          this.submitting = false;

          this.success = true;

          this.error = '';


          setTimeout(() => {

            this.router.navigate([
              '/login'
            ]);

          }, 2000);
        },


        error: (err) => {

          this.submitting = false;


          console.error(
            'Registration error:',
            err
          );


          if (
            err.error &&
            err.error.error
          ) {

            this.error =
              err.error.error;

          } else {

            this.error =
              'Registration failed. Please try again.';
          }
        }

      });
  }
}