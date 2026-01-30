import api from './api';
import { ParseSMSRequest, ParsedSMSResponse, RegexTemplate, RegexRequest, Submission } from '../types';

/**
 * Maker service for SMS parsing and template management.
 */

export const makerService = {
  /**
   * Parse SMS using active templates.
   */
  parseSMS: async (data: ParseSMSRequest): Promise<ParsedSMSResponse> => {
    const response = await api.post<ParsedSMSResponse>('/maker/parse-sms', data);
    return response.data;
  },

  /**
   * Submit parsed SMS for checker approval.
   */
  submitParsedSMS: async (data: any): Promise<{ message: string }> => {
    const response = await api.post('/maker/submit-parsed-sms', data);
    return response.data;
  },

  /**
   * Create new regex template.
   */
  createTemplate: async (data: RegexTemplate): Promise<RegexTemplate> => {
    const response = await api.post<RegexTemplate>('/maker/create-template', data);
    return response.data;
  },

  /**
   * Test regex pattern.
   */
  testRegex: async (regexPattern: string, sampleSms: string): Promise<ParsedSMSResponse> => {
    const response = await api.post<ParsedSMSResponse>('/maker/test-regex', {
      regexPattern,
      sampleSms,
    });
    return response.data;
  },

  /**
   * Submit template for approval.
   */
  submitTemplate: async (templateId: number): Promise<{ message: string }> => {
    const response = await api.post(`/maker/submit-template/${templateId}`);
    return response.data;
  },

  /**
   * Get maker's submissions.
   */
  getMySubmissions: async (): Promise<Submission[]> => {
    const response = await api.get<Submission[]>('/maker/my-submissions');
    return response.data;
  },

  /**
   * Get maker's templates.
   */
  getMyTemplates: async (): Promise<RegexTemplate[]> => {
    const response = await api.get<RegexTemplate[]>('/maker/my-templates');
    return response.data;
  },

  /**
   * Get active templates.
   */
  getActiveTemplates: async (): Promise<RegexTemplate[]> => {
    const response = await api.get<RegexTemplate[]>('/maker/active-templates');
    return response.data;
  },

  /**
   * Get template requests from users (notifications for makers).
   */
  getRegexRequests: async (): Promise<RegexRequest[]> => {
    const response = await api.get<RegexRequest[]>('/maker/regex-requests');
    return response.data;
  },

  /**
   * Get standard field names reference for template creation.
   * Returns curated list of 64 standard field names organized by category.
   */
  getStandardFieldNames: async (): Promise<{
    standardFields: string[];
    suggestions: Record<string, string>;
    categories: Record<string, string[]>;
  }> => {
    const response = await api.get('/maker/field-names');
    return response.data;
  },
};
