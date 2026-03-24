import { Component, ViewChild, ElementRef, AfterViewChecked } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ChatMessage } from '../../models/chat-message.model';
import { ChatService } from '../../core/services/chat.service';

type Mode = 'STUDENT' | 'INVOICE' | 'IMPORT_USER' | 'IMPORT_ADMIN';

@Component({
  selector: 'app-chat',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './chat.component.html',
  styleUrls: ['./chat.component.css']
})
export class ChatComponent implements AfterViewChecked {

  @ViewChild('scrollMe') private myScrollContainer!: ElementRef;

  messages: ChatMessage[] = [];
  userInput = '';
  isOpen = false;
  isLoading = false;

  selectedMode: Mode | null = null;

  constructor(private chatService: ChatService) {
    this.messages.push({
      sender: 'bot',
      message: 'Hi 👋 I\'m your assistant. How can I help you today?',
      timestamp: new Date()
    });
  }

  /* ---------------- Lifecycle ---------------- */

  ngAfterViewChecked(): void {
    this.scrollToBottom();
  }

  private scrollToBottom(): void {
    try {
      this.myScrollContainer.nativeElement.scrollTop =
        this.myScrollContainer.nativeElement.scrollHeight;
    } catch {}
  }

  /* ---------------- UI Controls ---------------- */

  toggleChat(): void {
    this.isOpen = !this.isOpen;
  }

  selectMode(mode: Mode): void {
    this.selectedMode = mode;

    const modeMessages = {
      STUDENT: '📘 Mode: Student Records',
      INVOICE: '💰 Mode: Invoice Management',
      IMPORT_USER: '📦 Mode: Import (User)',
      IMPORT_ADMIN: '🔐 Mode: Import (Admin)'
    };

    this.messages.push({
      sender: 'bot',
      message: modeMessages[mode],
      timestamp: new Date()
    });
  }

  goBack(): void {
    this.selectedMode = null;
    this.messages.push({
      sender: 'bot',
      message: 'Main menu. What else can I help with?',
      timestamp: new Date()
    });
  }

  /* ---------------- Messaging ---------------- */

  sendMessage(): void {
    if (!this.userInput.trim() || !this.selectedMode || this.isLoading) return;

    const question = this.userInput.trim();

    this.messages.push({
      sender: 'user',
      message: question,
      timestamp: new Date()
    });

    this.userInput = '';
    this.isLoading = true;

    let apiCall;

    switch (this.selectedMode) {
      case 'STUDENT':
        apiCall = this.chatService.askStudent(question);
        break;
      case 'INVOICE':
        apiCall = this.chatService.askInvoice(question);
        break;
      case 'IMPORT_USER':
        apiCall = this.chatService.askImportUser(question);
        break;
      case 'IMPORT_ADMIN':
        apiCall = this.chatService.askImportAdmin(question);
        break;
    }

    apiCall.subscribe({
      next: (response: string) => this.handleResponse(response),
      error: () => this.handleError()
    });
  }

  private handleResponse(message: string): void {
    this.isLoading = false;
    this.messages.push({
      sender: 'bot',
      message: message,
      timestamp: new Date()
    });
  }

  private handleError(): void {
    this.isLoading = false;
    this.messages.push({
      sender: 'bot',
      message: '❌ Sorry, I encountered an error. Please try again.',
      timestamp: new Date()
    });
  }
}