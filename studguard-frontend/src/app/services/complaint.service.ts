import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface Complaint {
  id?: number;
  studentId?: number;
  studentName?: string;
  collegeId?: number | null;
  collegeName?: string;
  departmentId?: number | null;
  departmentName?: string;
  category: string;
  subject: string;
  description: string;
  priority: string;
  status: string;
  assignedTo?: number | null;
  assignedBy?: number | null;
  resolutionComment?: string;
  resolvedAt?: string | null;
  closedAt?: string | null;
  reviewedAt?: string | null;
  submittedAt?: string;
  createdAt?: string;
  updatedAt?: string;
  images?: ComplaintImage[];
}

export interface ComplaintImage {
  id: number;
  complaintId: number;
  imageUrl: string;
  imageName: string;
  fileSize: number;
  contentType: string;
  uploadedAt: string;
  isActive: boolean;
}

@Injectable({
  providedIn: 'root'
})
export class ComplaintService {
  private apiUrl = 'http://localhost:9192/api/complaints';

  constructor(private http: HttpClient) {}

  createComplaint(complaint: Complaint): Observable<Complaint> {
    return this.http.post<Complaint>(this.apiUrl, complaint);
  }

  getComplaints(): Observable<Complaint[]> {
    return this.http.get<Complaint[]>(this.apiUrl);
  }

  getComplaint(id: number): Observable<Complaint> {
    return this.http.get<Complaint>(`${this.apiUrl}/${id}`);
  }

  updateComplaint(id: number, complaint: Partial<Complaint>): Observable<Complaint> {
    return this.http.put<Complaint>(`${this.apiUrl}/${id}`, complaint);
  }

  updateStatus(id: number, status: string, resolutionComment?: string): Observable<Complaint> {
    return this.http.put<Complaint>(`${this.apiUrl}/${id}/status`, { status, resolutionComment });
  }

  uploadImages(complaintId: number, files: File[]): Observable<any> {
    const formData = new FormData();
    files.forEach(file => formData.append('images', file));
    return this.http.post(`${this.apiUrl}/${complaintId}/images`, formData);
  }

  getImages(complaintId: number): Observable<ComplaintImage[]> {
    return this.http.get<ComplaintImage[]>(`${this.apiUrl}/${complaintId}/images`);
  }

  deleteImage(complaintId: number, imageId: number): Observable<any> {
    return this.http.delete(`${this.apiUrl}/${complaintId}/images/${imageId}`);
  }

  getStats(): Observable<any> {
    return this.http.get(`${this.apiUrl}/stats`);
  }

  getFacultyForAdmin(): Observable<any[]> {
    return this.http.get<any[]>(`${this.apiUrl}/faculty`);
  }

  assignComplaint(id: number, facultyId: number): Observable<any> {
    return this.http.put(`${this.apiUrl}/${id}/assign`, { facultyId });
  }
}