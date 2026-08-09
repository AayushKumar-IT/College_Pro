import { Component, OnInit } from '@angular/core';
import { AuthService } from '../../services/auth.service';
import { ComplaintService } from '../../services/complaint.service';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.css']
})
export class DashboardComponent implements OnInit {
  user: any;
  stats: any = {
    total: 0,
    pending: 0,
    assigned: 0,
    inProgress: 0,
    resolved: 0,
    closed: 0,
    rejected: 0
  };
  loading = true;

  constructor(
    private authService: AuthService,
    private complaintService: ComplaintService
  ) {}

  ngOnInit() {
    this.user = this.authService.getUser();
    this.loadStats();
  }

  loadStats() {
    this.complaintService.getStats().subscribe({
      next: (data) => {
        this.stats = data;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
      }
    });
  }

  getRole(): string {
    return this.user?.role || '';
  }

  isStudent(): boolean {
    return this.authService.isStudent();
  }

  isFaculty(): boolean {
    return this.authService.isFaculty();
  }

  isAdmin(): boolean {
    return this.authService.isCollegeAdmin() || this.authService.isSuperAdmin();
  }
}