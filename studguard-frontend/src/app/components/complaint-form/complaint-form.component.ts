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
  categories = ['Academic', 'Hostel', 'Library', 'Examination', 'Fee Concerns', 'Technical', 'Placement', 'Infrastructure'];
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
    if (user && user.collegeId) {
      this.collegeService.getDepartments(user.collegeId).subscribe({
        next: (data) => {
          this.departments = data;
        },
        error: () => {
          console.error('Error loading departments');
        }
      });
    }
  }

  onSubmit() {
    if (this.complaintForm.invalid) {
      this.error = 'Please fill in all required fields';
      return;
    }

    this.submitting = true;
    this.error = '';

    this.complaintService.createComplaint(this.complaintForm.value).subscribe({
      next: () => {
        this.submitting = false;
        this.router.navigate(['/complaints']);
      },
      error: () => {
        this.submitting = false;
        this.error = 'Failed to submit complaint. Please try again.';
      }
    });
  }
}