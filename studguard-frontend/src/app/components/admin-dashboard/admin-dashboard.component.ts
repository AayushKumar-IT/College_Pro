import { Component, OnInit } from '@angular/core';
import { ComplaintService } from '../../services/complaint.service';
import { CollegeService } from '../../services/college.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-admin-dashboard',
  templateUrl: './admin-dashboard.component.html',
  styleUrls: ['./admin-dashboard.component.css']
})
export class AdminDashboardComponent implements OnInit {
  stats: any = {};
  complaints: any[] = [];
  colleges: any[] = [];
  loading = true;
  user: any;

  constructor(
    private complaintService: ComplaintService,
    private collegeService: CollegeService,
    private authService: AuthService
  ) {}

  ngOnInit() {
    this.user = this.authService.getUser();
    this.loadData();
  }

  loadData() {
    this.complaintService.getStats().subscribe({
      next: (stats) => {
        this.stats = stats;
      },
      error: () => console.error('Error loading stats')
    });

    this.complaintService.getComplaints().subscribe({
      next: (data) => {
        this.complaints = data;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      }
    });

    if (this.authService.isSuperAdmin()) {
      this.collegeService.getColleges().subscribe({
        next: (data) => this.colleges = data,
        error: () => console.error('Error loading colleges')
      });
    }
  }

  isSuperAdmin(): boolean {
    return this.authService.isSuperAdmin();
  }

  isCollegeAdmin(): boolean {
    return this.authService.isCollegeAdmin();
  }
}