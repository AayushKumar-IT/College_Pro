import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ComplaintService } from '../../services/complaint.service';
import { CollegeService } from '../../services/college.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-complaint-form',
  templateUrl: './complaint-form.component.html',
  styleUrls: ['./complaint-form.component.css']
})
export class ComplaintFormComponent implements OnInit {
  complaintForm: FormGroup;

departments: any[] = [];

showAddDepartment = false;
newDepartmentName = '';
addingDepartment = false;
departmentError = '';

categories = [
  'Academic',
  'Examination & Results',
  'Hostel & Accommodation',
  'Library',
  'Fees & Finance',
  'Infrastructure & Facilities',
  'IT & Technical Support',
  'Placement & Internship',
  'Transport',
  'Canteen & Food Services',
  'Student Services & Administration',
  'Safety & Security',
  'Ragging & Harassment',
  'Other / General'
];

priorities = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];

submitting = false;
error = '';

  constructor(
    private fb: FormBuilder,
    private complaintService: ComplaintService,
    private collegeService: CollegeService,
    private authService: AuthService,
    private router: Router
  ) {
    this.complaintForm = this.fb.group({
      category: ['', Validators.required],
      subject: ['', [Validators.required, Validators.minLength(5)]],
      description: ['', [Validators.required, Validators.minLength(20)]],
      priority: ['MEDIUM', Validators.required],
      departmentId: ['', Validators.required]
    });
  }

  ngOnInit() {
    this.loadDepartments();
  }

  loadDepartments() {
    const user = this.authService.getUser();
    const collegeId = user && user.collegeId ? user.collegeId : null;
    this.collegeService.getDepartments(collegeId).subscribe({
      next: (data) => {
        this.departments = data || [];
      },
      error: (err) => {
        console.error('Error loading departments:', err);
      }
    });
  }

  onDepartmentChange(event: Event) {
    const select = event.target as HTMLSelectElement;

    if (select.value === 'ADD_NEW') {
      this.showAddDepartment = true;

      // Clear the actual department selection
      this.complaintForm.get('departmentId')?.setValue('');

      this.departmentError = '';
    } else {
      this.showAddDepartment = false;
      this.departmentError = '';
    }
  }

  addMissingDepartment() {
    const name = this.newDepartmentName.trim();

    if (!name) {
      this.departmentError = 'Please enter a department name.';
      return;
    }

    if (name.length < 3) {
      this.departmentError = 'Department name must be at least 3 characters.';
      return;
    }

    this.addingDepartment = true;
    this.departmentError = '';

    this.collegeService.addMissingDepartment(name).subscribe({
      next: (newDepartment) => {
        console.log('New department added:', newDepartment);

        // Add it to the dropdown if not already present
        if (!this.departments.some(d => d.id === newDepartment.id)) {
          this.departments.push(newDepartment);
        }

        // Automatically select the new department
        this.complaintForm
          .get('departmentId')
          ?.setValue(newDepartment.id);

        // Reset the add department section
        this.newDepartmentName = '';
        this.showAddDepartment = false;
        this.addingDepartment = false;
      },
      error: (err) => {
        console.error('ADD DEPARTMENT ERROR:', err);
        this.addingDepartment = false;

        if (err.status === 409) {
          this.departmentError = 'This department already exists.';
        } else if (err.status === 403) {
          this.departmentError = 'You are not authorized to add a department.';
        } else {
          this.departmentError = 'Failed to add department. Please try again.';
        }
      }
    });
  }

  onSubmit() {
    if (this.complaintForm.invalid) {
      this.error = 'Please fill in all required fields';
      this.complaintForm.markAllAsTouched();
      return;
    }

    this.submitting = true;
    this.error = '';

    const formVal = this.complaintForm.value;
    const payload: any = {
      category: formVal.category,
      subject: formVal.subject ? formVal.subject.trim() : '',
      description: formVal.description ? formVal.description.trim() : '',
      priority: formVal.priority || 'MEDIUM',
      departmentId: formVal.departmentId && !isNaN(Number(formVal.departmentId)) ? Number(formVal.departmentId) : null
    };

    console.log('Submitting complaint payload:', payload);

    this.complaintService.createComplaint(payload).subscribe({
      next: (response) => {
        console.log('Complaint created successfully:', response);
        this.submitting = false;
        this.router.navigate(['/complaints']);
      },
      error: (err) => {
        this.submitting = false;
        console.error('Complaint submission failed. Status:', err.status, 'Error:', err.error, 'Full error:', err);

        // Show the actual error from the backend
        if (err.error && typeof err.error === 'object' && err.error.error) {
          this.error = err.error.error;
        } else if (err.error && typeof err.error === 'string' && err.error.trim().length > 0) {
          this.error = err.error;
        } else if (err.message) {
          this.error = `Error ${err.status}: ${err.message}`;
        } else {
          this.error = `Error ${err.status}: Failed to submit complaint. Please try again.`;
        }
      }
    });
  }
}