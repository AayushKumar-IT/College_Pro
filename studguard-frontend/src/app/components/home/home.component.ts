import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent implements OnInit {
  currentYear = new Date().getFullYear();
  isLoggedIn = false;
  user: any = null;

  features = [
    {
      icon: '📝',
      title: 'Submit Complaints',
      description: 'Students can easily submit complaints with detailed descriptions and up to 4 images',
      tag: 'Easy'
    },
    {
      icon: '📊',
      title: 'Real-Time Tracking',
      description: 'Track complaint status in real-time with complete transparency',
      tag: 'Live'
    },
    {
      icon: '🔔',
      title: 'Instant Notifications',
      description: 'Get notified instantly when your complaint status changes or gets updated',
      tag: 'Instant'
    },
    {
      icon: '👥',
      title: 'Role-Based Access',
      description: 'Different access levels for Students, Faculty, Admins, and Super Admins',
      tag: 'Secure'
    }
    /*{
      icon: '📸',
      title: 'Image Upload',
      description: 'Upload up to 4 images per complaint for better context and evidence',
      tag: 'Visual'
    }*/,
    {
      icon: '📈',
      title: 'Analytics Dashboard',
      description: 'Comprehensive analytics and reports for administrators',
      tag: 'Smart'
    }
  ];

  workflowSteps = [
    {
      icon: '📝',
      title: 'Submit Complaint',
      description: 'Student submits complaint with details and images'
    },
    {
      icon: '👀',
      title: 'Under Review',
      description: 'Admin reviews the complaint and assigns to faculty'
    },
    {
      icon: '👨‍🏫',
      title: 'Assigned',
      description: 'Faculty receives the complaint and begins working on it'
    },
    {
      icon: '🔄',
      title: 'In Progress',
      description: 'Faculty investigates and works on resolution'
    },
    {
      icon: '✅',
      title: 'Resolved',
      description: 'Complaint is resolved with proper resolution comments'
    },
    {
      icon: '🔒',
      title: 'Closed',
      description: 'Student confirms resolution and complaint is closed'
    }
  ];

  constructor(
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit() {
    this.isLoggedIn = this.authService.isLoggedIn();
    if (this.isLoggedIn) {
      this.user = this.authService.getUser();
    }
  }

  scrollToSection(sectionId: string) {
    const element = document.getElementById(sectionId);
    if (element) {
      element.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }
  }

  getRoleDisplay(role: string): string {
    const roleMap: { [key: string]: string } = {
      'STUDENT': 'Student',
      'FACULTY': 'Faculty',
      'COLLEGE_ADMIN': 'Admin',
      'SUPER_ADMIN': 'Super Admin'
    };
    return roleMap[role] || role;
  }
}