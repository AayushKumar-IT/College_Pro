import { Component, OnInit } from '@angular/core';
import { ComplaintService, Complaint } from '../../services/complaint.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-complaints',
  templateUrl: './complaints.component.html',
  styleUrls: ['./complaints.component.css']
})
export class ComplaintsComponent implements OnInit {
  complaints: Complaint[] = [];
  loading = true;
  error = '';
  user: any;

  constructor(
    private complaintService: ComplaintService,
    private authService: AuthService
  ) {}

  ngOnInit() {
    this.user = this.authService.getUser();
    this.loadComplaints();
  }

  loadComplaints() {
    this.complaintService.getComplaints().subscribe({
      next: (data) => {
        this.complaints = data;
        this.loading = false;
      },
      error: () => {
        this.error = 'Failed to load complaints';
        this.loading = false;
      }
    });
  }

  getStatusClass(status: string): string {
    const classes: { [key: string]: string } = {
      'PENDING': 'status-pending',
      'ASSIGNED': 'status-assigned',
      'IN_PROGRESS': 'status-in-progress',
      'RESOLVED': 'status-resolved',
      'CLOSED': 'status-closed',
      'REJECTED': 'status-rejected'
    };
    return classes[status] || '';
  }

  getPriorityClass(priority: string): string {
    const classes: { [key: string]: string } = {
      'LOW': 'priority-low',
      'MEDIUM': 'priority-medium',
      'HIGH': 'priority-high',
      'URGENT': 'priority-urgent'
    };
    return classes[priority] || '';
  }

  getTimeAgo(date: string): string {
    if (!date) return '';
    const diff = Date.now() - new Date(date).getTime();
    const hours = Math.floor(diff / (1000 * 60 * 60));
    if (hours < 24) return hours + ' hours ago';
    const days = Math.floor(hours / 24);
    if (days < 7) return days + ' days ago';
    return new Date(date).toLocaleDateString();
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