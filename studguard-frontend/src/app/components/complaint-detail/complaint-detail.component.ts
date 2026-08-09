import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { ComplaintService, Complaint } from '../../services/complaint.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-complaint-detail',
  templateUrl: './complaint-detail.component.html',
  styleUrls: ['./complaint-detail.component.css']
})
export class ComplaintDetailComponent implements OnInit {
  complaint: Complaint | null = null;
  loading = true;
  error = '';
  user: any;
  statuses = ['PENDING', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'REJECTED'];
  priorities = ['LOW', 'MEDIUM', 'HIGH', 'URGENT'];
  isEditing = false;
  editData: any = {};

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private complaintService: ComplaintService,
    private authService: AuthService
  ) {}

  ngOnInit() {
    this.user = this.authService.getUser();
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.loadComplaint(+id);
    }
  }

  loadComplaint(id: number) {
    this.complaintService.getComplaint(id).subscribe({
      next: (data) => {
        this.complaint = data;
        this.editData = { ...data };
        this.loading = false;
      },
      error: () => {
        this.error = 'Failed to load complaint';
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

  canEdit(): boolean {
    if (!this.user || !this.complaint) return false;
    if (this.authService.isSuperAdmin()) return true;
    if (this.authService.isCollegeAdmin()) return true;
    if (this.authService.isFaculty() && this.complaint.assignedTo === this.user.id) return true;
    if (this.authService.isStudent() && this.complaint.studentId === this.user.id) return true;
    return false;
  }

  toggleEdit() {
    this.isEditing = !this.isEditing;
    if (this.isEditing && this.complaint) {
      this.editData = { ...this.complaint };
    }
  }

  saveEdit() {
    if (!this.complaint) return;
    
    const updateData: any = {};
    if (this.editData.status !== this.complaint.status) updateData.status = this.editData.status;
    if (this.editData.priority !== this.complaint.priority) updateData.priority = this.editData.priority;
    if (this.editData.category !== this.complaint.category) updateData.category = this.editData.category;
    if (this.editData.subject !== this.complaint.subject) updateData.subject = this.editData.subject;
    if (this.editData.description !== this.complaint.description) updateData.description = this.editData.description;

    if (Object.keys(updateData).length === 0) {
      this.isEditing = false;
      return;
    }

    this.complaintService.updateComplaint(this.complaint.id!, updateData).subscribe({
      next: (data) => {
        this.complaint = data;
        this.isEditing = false;
      },
      error: () => {
        this.error = 'Failed to update complaint';
      }
    });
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