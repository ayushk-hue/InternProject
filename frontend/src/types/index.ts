// User and Auth types
export interface User {
  username: string;
  email: string;
  role: 'MAKER' | 'CHECKER' | 'USER';
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface RegisterRequest {
  username: string;
  email: string;
  password: string;
  role: 'MAKER' | 'CHECKER' | 'USER';
}

export interface AuthResponse {
  token: string;
  username: string;
  role: string;
  expiresIn: number;
}

// SMS Parsing types
export interface ParseSMSRequest {
  rawSms: string;
  senderAddress: string;
}

export interface ParsedSMSResponse {
  templateId?: number;
  matchStatus: 'MATCHED' | 'NO_TEMPLATE_FOUND' | 'PARSE_FAILED';
  extractedFields?: Record<string, string>;
  message: string;
  matchedRegex?: string;
  bankName?: string;
  suggestTemplateCreation?: boolean;
  invalidFields?: string[];
  suggestions?: string[];
}

// Template types
export interface RegexTemplate {
  id?: number;
  bankName: string;
  senderAddress: string;
  templateType: string;
  regexPattern: string;
  fieldMappings?: string;
  sampleSms: string;
  status?: string;
  createdBy?: number;
  createdByUsername?: string;
  approvedBy?: number;
  approvedByUsername?: string;
}

// Submission types
export interface Submission {
  id: number;
  submissionType: 'NEW_TEMPLATE' | 'PARSED_SMS';
  templateId?: number;
  rawSms: string;
  senderAddress?: string;
  parsedData?: Record<string, string>;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  rejectionReason?: string;
  submittedAt: string;
  reviewedAt?: string;
  submittedBy: number;
  submittedByUsername: string;
  reviewedBy?: number;
  reviewedByUsername?: string;
  templateDetails?: RegexTemplate;
}

export interface ReviewRequest {
  action: 'APPROVE' | 'REJECT';
  rejectionReason?: string;
}

// Transaction types
export interface Transaction {
  id: number;
  transactionType: 'DEBIT' | 'CREDIT' | 'BILL';
  category?: string;
  amount: number;
  currency: string;
  accountId?: string;
  balance?: number;
  transactionDate?: string;
  merchantName?: string;
  referenceNumber?: string;
  paymentMode?: string;
  bankName?: string;
  rawSms?: string;
}

export interface FinancialSummary {
  totalCredits: number | null;
  totalDebits: number | null;
  currentBalance: number | null;
  transactionCount: number | null;
  categoryBreakdown: Record<string, number> | null;
}

export interface PageResponse<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  size: number;
  number: number;
}

// Bulk SMS Parsing types
export interface BulkSMSMessage {
  rawSms: string;
  senderAddress: string;
}

export interface BulkParseSMSRequest {
  messages: BulkSMSMessage[];
}

export interface BulkParseResult {
  index: number;
  success: boolean;
  parsedData?: ParsedSMSResponse;
  errorMessage?: string;
}

export interface BulkParseSMSResponse {
  totalProcessed: number;
  successCount: number;
  failedCount: number;
  results: BulkParseResult[];
}

// Regex Request types
export interface RegexRequest {
  id?: number;
  senderAddress: string;
  sampleSms: string;
  bankName?: string;
  requestedBy?: string;
  requestedAt?: string;
  status?: 'PENDING' | 'FULFILLED' | 'REJECTED';
  notes?: string;
}

// Transaction Stats types
export interface TransactionStats {
  totalTransactions: number;
  typeBreakdown: Record<string, number>;
  categoryBreakdown: Record<string, number>;
  recentTransactions: number;
}
