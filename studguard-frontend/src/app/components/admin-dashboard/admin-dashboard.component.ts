import { Component, OnInit } from '@angular/core';
import { ComplaintService } from '../../services/complaint.service';
import { CollegeService } from '../../services/college.service';
import { AuthService } from '../../services/auth.service';
import { TokenService, AuthToken } from '../../services/token.service';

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

  // Faculty list (for college admin)
  facultyList: any[] = [];
  facultyLoading = false;

  // Assign complaint
  assigningComplaintId: number | null = null;
  selectedFacultyId: number | null = null;
  assignError = '';
  assignSuccess = '';

  // Token management
  tokens: AuthToken[] = [];
  tokensLoading = false;
  tokenError = '';
  tokenSuccess = '';
  generatingToken = false;
  newTokenPurpose = 'ADMIN_ACCESS';
  newTokenExpiryHours = 24;
  newlyGeneratedToken = '';
  copiedTokenId: number | null = null;

  constructor(
    private complaintService: ComplaintService,
    private collegeService: CollegeService,
    private authService: AuthService,
    private tokenService: TokenService
  ) {}

  ngOnInit() {
    this.user = this.authService.getUser();
    this.loadData();
    if (this.authService.isSuperAdmin()) {
      this.loadTokens();
    }
    if (this.authService.isCollegeAdmin() || this.authService.isSuperAdmin()) {
      this.loadFaculty();
    }
  }

  loadData() {
    this.complaintService.getStats().subscribe({
      next: (stats) => { this.stats = stats; },
      error: () => console.error('Error loading stats')
    });

    this.complaintService.getComplaints().subscribe({
      next: (data) => { this.complaints = data; this.loading = false; },
      error: () => { this.loading = false; }
    });

    if (this.authService.isSuperAdmin()) {
      this.collegeService.getColleges().subscribe({
        next: (data) => this.colleges = data,
        error: () => console.error('Error loading colleges')
      });
    }
  }

  loadFaculty() {
    this.facultyLoading = true;
    this.complaintService.getFacultyForAdmin().subscribe({
      next: (data) => { this.facultyList = data; this.facultyLoading = false; },
      error: () => { this.facultyLoading = false; }
    });
  }

  // Open assign panel for a complaint
  openAssign(complaintId: number) {
    this.assigningComplaintId = complaintId;
    this.selectedFacultyId = null;
    this.assignError = '';
    this.assignSuccess = '';
  }

  closeAssign() {
    this.assigningComplaintId = null;
    this.selectedFacultyId = null;
    this.assignError = '';
    this.assignSuccess = '';
  }

  confirmAssign() {
    if (!this.assigningComplaintId || !this.selectedFacultyId) {
      this.assignError = 'Please select a faculty member.';
      return;
    }
    this.assignError = '';
    this.complaintService.assignComplaint(this.assigningComplaintId, this.selectedFacultyId).subscribe({
      next: () => {
        this.assignSuccess = 'Complaint assigned successfully!';
        this.loadData();
        setTimeout(() => this.closeAssign(), 1500);
      },
      error: (err) => {
        this.assignError = err.error?.error || 'Failed to assign complaint.';
      }
    });
  }

  getFacultyName(id: number | null): string {
    if (!id) return '—';
    const f = this.facultyList.find(x => x.id === id);
    return f ? `${f.fullName} (${f.department || 'No dept'})` : `ID #${id}`;
  }

  // Token management
  loadTokens() {
    this.tokensLoading = true;
    this.tokenService.getTokens().subscribe({
      next: (data) => { this.tokens = data; this.tokensLoading = false; },
      error: () => { this.tokensLoading = false; }
    });
  }

  generateToken() {
    this.generatingToken = true;
    this.tokenError = '';
    this.tokenSuccess = '';
    this.newlyGeneratedToken = '';

    this.tokenService.generateToken(this.newTokenPurpose, this.newTokenExpiryHours).subscribe({
      next: (res) => {
        this.newlyGeneratedToken = res.token;
        this.tokenSuccess = 'Token generated successfully. Copy it and share with the user.';
        this.generatingToken = false;
        this.loadTokens();
      },
      error: (err) => {
        this.tokenError = err.error?.error || 'Failed to generate token.';
        this.generatingToken = false;
      }
    });
  }

  copyToken(token: string, id: number) {
    navigator.clipboard.writeText(token).then(() => {
      this.copiedTokenId = id;
      setTimeout(() => this.copiedTokenId = null, 2000);
    });
  }

  revokeToken(id: number) {
    if (!confirm('Revoke this token? It will no longer be usable for registration.')) return;
    this.tokenService.revokeToken(id).subscribe({
      next: () => { this.loadTokens(); },
      error: () => alert('Failed to revoke token.')
    });
  }

  purposeLabel(purpose: string): string {
    if (purpose === 'ADMIN_ACCESS') return 'College Admin';
    if (purpose === 'FACULTY_ACCESS') return 'Faculty';
    return purpose;
  }

  isSuperAdmin(): boolean { return this.authService.isSuperAdmin(); }
  isCollegeAdmin(): boolean { return this.authService.isCollegeAdmin(); }
}