import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { makerService } from '../services/makerService';
import { toast } from 'sonner';
import { Send, FileText, Sparkles, Clock, CheckCircle2, XCircle, Plus, TestTube, ChevronDown, Bell, MessageSquare, AtSign, Info, AlertTriangle, Shield } from 'lucide-react';
import { motion, AnimatePresence } from 'framer-motion';

const MakerDashboard: React.FC = () => {
  const [rawSms, setRawSms] = useState('');
  const [senderAddress, setSenderAddress] = useState('');
  const [parsedResult, setParsedResult] = useState<any>(null);
  const [loading, setLoading] = useState(false);
  const [expandedSubmissions, setExpandedSubmissions] = useState<Set<number>>(new Set());
  const [expandedRegexRequests, setExpandedRegexRequests] = useState<Set<number>>(new Set());
  
  // Template creation state
  const [showTemplateCreation, setShowTemplateCreation] = useState(false);
  const [templateData, setTemplateData] = useState({
    bankName: '',
    senderAddress: '',
    templateType: 'DEBIT',
    regexPattern: '',
    sampleSms: '',
  });
  const [testResult, setTestResult] = useState<any>(null);
  const [testLoading, setTestLoading] = useState(false);
  const [submitTemplateLoading, setSubmitTemplateLoading] = useState(false);
  
  // Smart field detection state
  const [detectedFields, setDetectedFields] = useState<Array<{name: string, value: string, type: string}>>([]);
  const [showAdvancedMode, setShowAdvancedMode] = useState(false);
  const [isAutoDetecting, setIsAutoDetecting] = useState(false);
  
  // Field names guide state
  const [showFieldNamesModal, setShowFieldNamesModal] = useState(false);

  const { data: mySubmissions } = useQuery({
    queryKey: ['mySubmissions'],
    queryFn: () => makerService.getMySubmissions(),
  });

  const { data: regexRequests } = useQuery({
    queryKey: ['makerRegexRequests'],
    queryFn: () => makerService.getRegexRequests(),
  });
  
  const { data: fieldNamesGuide } = useQuery({
    queryKey: ['fieldNames'],
    queryFn: () => makerService.getStandardFieldNames(),
  });

  const handleParseSMS = async () => {
    if (!rawSms || !senderAddress) {
      toast.error('Please provide SMS text and sender address');
      return;
    }

    setLoading(true);
    try {
      const result = await makerService.parseSMS({ rawSms, senderAddress });
      setParsedResult(result);
      
      if (result.matchStatus === 'MATCHED') {
        toast.success('SMS parsed successfully! ✨');
      } else if (result.matchStatus === 'NO_TEMPLATE_FOUND') {
        toast.warning('No template found. Please create a new template.');
      } else {
        toast.warning(result.message);
      }
    } catch (error) {
      setParsedResult(null);
    } finally {
      setLoading(false);
    }
  };

  const handleCreateTemplate = () => {
    // Pre-fill the template form with SMS data
    setTemplateData({
      bankName: '',
      senderAddress: senderAddress,
      templateType: 'DEBIT',
      regexPattern: '',
      sampleSms: rawSms,
    });
    setShowTemplateCreation(true);
    setTestResult(null);
    setDetectedFields([]);
    setShowAdvancedMode(false);
    
    // Auto-detect fields if SMS is present
    if (rawSms) {
      handleAutoDetectFields(rawSms);
    }
  };

  const handleCreateTemplateFromRequest = (request: { senderAddress: string; sampleSms: string; bankName?: string }) => {
    setTemplateData({
      bankName: request.bankName || '',
      senderAddress: request.senderAddress,
      templateType: 'DEBIT',
      regexPattern: '',
      sampleSms: request.sampleSms,
    });
    setShowTemplateCreation(true);
    setTestResult(null);
    setDetectedFields([]);
    setShowAdvancedMode(false);
    if (request.sampleSms) {
      handleAutoDetectFields(request.sampleSms);
    }
    setExpandedRegexRequests(new Set());
    toast.success('Template form filled from user request');
  };
  
  // Smart field detection - parses any SMS format and extracts potential fields
  const handleAutoDetectFields = (smsText: string) => {
    setIsAutoDetecting(true);
    try {
      const fields: Array<{name: string, value: string, type: string}> = [];
      
      // 1. Detect amounts (INR, USD, Rs, etc.) - Enhanced patterns
      const amountPatterns = [
        { regex: /(?:INR|Rs\.?|USD|EUR|GBP|₹)\s*([\d,]+(?:\.\d{1,2})?)/gi, name: 'amount', type: 'currency' },
        { regex: /(?:debited|credited|spent|withdrawn|paid|transferred|purchase|txn)\s+(?:for|of|amount|with)?\s*(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)/gi, name: 'amount', type: 'currency' },
        { regex: /(?:amount|amt|value|total)[\s:]+(?:INR|Rs\.?|₹)?\s*([\d,]+(?:\.\d{1,2})?)/gi, name: 'amount', type: 'currency' },
        { regex: /(?:of|for)\s+(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)/gi, name: 'amount', type: 'currency' },
        // Standalone amounts with currency symbols
        { regex: /(?:INR|Rs\.?|₹)\s*([\d,]+(?:\.\d{1,2})?)/gi, name: 'amount', type: 'currency' },
      ];
      
      for (const pattern of amountPatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1])) {
            const existingCount = fields.filter(f => f.name.startsWith('amount')).length;
            fields.push({ 
              name: existingCount === 0 ? 'amount' : `amount${existingCount + 1}`,
              value: match[1],
              type: pattern.type
            });
          }
        });
      }
      
      // 2. Detect account numbers (masked or full) - Enhanced patterns
      const accountPatterns = [
        { regex: /(?:A\/c|Acc|Account|a\/c|AC)[\s:No.#]*([X\d\-\s]{4,}?)(?:\s|$|\.)/gi, name: 'accountId', type: 'account' },
        { regex: /(?:from|to)\s+(?:A\/c|account|AC)?\s*([X\d\-\s]{4,}?)(?:\s|$|\.)/gi, name: 'accountId', type: 'account' },
        // Masked accounts like XX1234 or XXXX1234
        { regex: /\b(X{2,}\d{4,})\b/g, name: 'accountId', type: 'account' },
      ];
      
      for (const pattern of accountPatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1]) {
            const cleanValue = match[1].trim();
            if (!fields.find(f => f.value === cleanValue) && cleanValue.length >= 4) {
              const existingCount = fields.filter(f => f.name.startsWith('accountId')).length;
              fields.push({ 
                name: existingCount === 0 ? 'accountId' : `accountId${existingCount + 1}`,
                value: cleanValue,
                type: pattern.type
              });
            }
          }
        });
      }
      
      // 3. Detect dates - Enhanced with more formats
      const datePatterns = [
        { regex: /\b(\d{1,2}[-\/\.]\d{1,2}[-\/\.]\d{2,4})\b/g, name: 'date', type: 'date' },
        { regex: /\b(\d{1,2}-[A-Z]{3}-\d{2,4})\b/gi, name: 'date', type: 'date' },
        { regex: /\b(\d{1,2}\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{2,4})\b/gi, name: 'date', type: 'date' },
        // Format: 2024-01-28
        { regex: /\b(\d{4}[-\/\.]\d{1,2}[-\/\.]\d{1,2})\b/g, name: 'date', type: 'date' },
        // Format: on 28-Jan or dated 28-Jan
        { regex: /(?:on|dated|date)\s+(\d{1,2}[-\/][A-Za-z]{3}(?:[-\/]\d{2,4})?)/gi, name: 'date', type: 'date' },
      ];
      
      for (const pattern of datePatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1])) {
            const existingCount = fields.filter(f => f.name.startsWith('date')).length;
            fields.push({ 
              name: existingCount === 0 ? 'date' : `date${existingCount + 1}`,
              value: match[1],
              type: pattern.type
            });
          }
        });
      }
      
      // 4. Detect balance - Enhanced patterns
      const balancePatterns = [
        { regex: /(?:balance|bal|available balance|avail\.?\s*bal|current balance|total balance)[\s:]+(?:INR|Rs\.?|₹)?\s*([\d,]+\.?\d*)/gi, name: 'balance', type: 'currency' },
        { regex: /(?:balance|bal)[\s:]+(?:is\s+)?(?:INR|Rs\.?|₹)?\s*([\d,]+\.?\d*)/gi, name: 'balance', type: 'currency' },
      ];
      
      for (const pattern of balancePatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1])) {
            const existingCount = fields.filter(f => f.name.startsWith('balance')).length;
            fields.push({ 
              name: existingCount === 0 ? 'balance' : `balance${existingCount + 1}`,
              value: match[1],
              type: pattern.type
            });
          }
        });
      }
      
      // 5. Detect reference numbers - Enhanced patterns
      const refPatterns = [
        { regex: /(?:ref(?:erence)?|txn|transaction|utr|rrn|trans(?:action)?\s+(?:id|no|number)|ref\s+no)[\s:#]*([A-Z0-9]{6,})/gi, name: 'referenceNumber', type: 'reference' },
        // Standalone reference numbers
        { regex: /\b([A-Z]{2,}\d{8,})\b/g, name: 'referenceNumber', type: 'reference' },
        { regex: /\b(\d{10,})\b/g, name: 'referenceNumber', type: 'reference' },
      ];
      
      for (const pattern of refPatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1])) {
            const existingCount = fields.filter(f => f.name.startsWith('referenceNumber')).length;
            fields.push({ 
              name: existingCount === 0 ? 'referenceNumber' : `referenceNumber${existingCount + 1}`,
              value: match[1],
              type: pattern.type
            });
          }
        });
      }
      
      // 6. Detect merchant/vendor names - Enhanced patterns
      const merchantPatterns = [
        { regex: /(?:at|to|from|merchant|vendor)\s+([A-Z][A-Za-z0-9\s\.\-&]{2,30}?)(?:\s+on|\s+dated|\s+for|\.|,|$)/g, name: 'merchant', type: 'text' },
        // VPA/UPI patterns
        { regex: /(?:to|from)\s+([a-zA-Z0-9\.\-_]+@[a-zA-Z]+)/g, name: 'merchant', type: 'text' },
        // Merchant with transaction words
        { regex: /(?:purchase|payment|paid|transfer)\s+(?:at|to|for)\s+([A-Z][A-Za-z0-9\s\.\-&]{2,30}?)(?:\s|$|\.)/gi, name: 'merchant', type: 'text' },
      ];
      
      for (const pattern of merchantPatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1].trim())) {
            const value = match[1].trim();
            // Filter out common words and already captured values
            const excludeWords = ['INR', 'USD', 'Account', 'Balance', 'Date', 'Time', 'Card', 'Your', 'The'];
            const isExcluded = excludeWords.some(word => value.toUpperCase().includes(word.toUpperCase()));
            const isAlreadyAmount = fields.some(f => f.type === 'currency' && value.includes(f.value));
            
            if (!isExcluded && !isAlreadyAmount && value.length >= 3) {
              const existingCount = fields.filter(f => f.name.startsWith('merchant')).length;
              fields.push({ 
                name: existingCount === 0 ? 'merchant' : `merchant${existingCount + 1}`,
                value: value,
                type: pattern.type
              });
            }
          }
        });
      }
      
      // 7. Detect currency - Enhanced
      const currencyMatch = smsText.match(/\b(INR|USD|EUR|GBP|AED|SGD|Rs\.?|₹)\b/i);
      if (currencyMatch && !fields.find(f => f.name === 'currency')) {
        fields.push({ 
          name: 'currency',
          value: currencyMatch[1],
          type: 'text'
        });
      }
      
      // 8. Detect card numbers (masked) - Enhanced patterns
      const cardPatterns = [
        { regex: /(?:card|Card No\.?|Debit Card|Credit Card)[\s:]*([X\d]{4}[\s\*]*[X\d]{4}[\s\*]*[X\d]{4}[\s\*]*\d{4})/gi, name: 'cardNumber', type: 'card' },
        // Shorter masked format: XX1234
        { regex: /(?:card|Card)[\s:]*([X]{2,}\d{4})/gi, name: 'cardNumber', type: 'card' },
        // Last 4 digits
        { regex: /(?:ending|ending with|last\s+4\s+digits?)[\s:]*(\d{4})/gi, name: 'cardNumber', type: 'card' },
      ];
      
      for (const pattern of cardPatterns) {
        const cardMatches = Array.from(smsText.matchAll(pattern.regex));
        cardMatches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1])) {
            const existingCount = fields.filter(f => f.name.startsWith('cardNumber')).length;
            fields.push({ 
              name: existingCount === 0 ? 'cardNumber' : `cardNumber${existingCount + 1}`,
              value: match[1],
              type: pattern.type
            });
          }
        });
      }
      
      // 9. Detect time
      const timePatterns = [
        { regex: /\b(\d{1,2}:\d{2}(?::\d{2})?\s*(?:AM|PM|am|pm)?)\b/g, name: 'time', type: 'text' },
        { regex: /(?:at|on)\s+(\d{1,2}:\d{2})/gi, name: 'time', type: 'text' },
      ];
      
      for (const pattern of timePatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1])) {
            const existingCount = fields.filter(f => f.name.startsWith('time')).length;
            fields.push({ 
              name: existingCount === 0 ? 'time' : `time${existingCount + 1}`,
              value: match[1],
              type: pattern.type
            });
          }
        });
      }
      
      // 10. Detect payment modes
      const paymentModePatterns = [
        { regex: /(?:via|through|using|by)\s+(UPI|NEFT|RTGS|IMPS|Net Banking|Debit Card|Credit Card|ATM|Mobile Banking)/gi, name: 'paymentMode', type: 'text' },
      ];
      
      for (const pattern of paymentModePatterns) {
        const matches = Array.from(smsText.matchAll(pattern.regex));
        matches.forEach((match) => {
          if (match[1] && !fields.find(f => f.value === match[1])) {
            const existingCount = fields.filter(f => f.name.startsWith('paymentMode')).length;
            fields.push({ 
              name: existingCount === 0 ? 'paymentMode' : `paymentMode${existingCount + 1}`,
              value: match[1],
              type: pattern.type
            });
          }
        });
      }
      
      // 11. Detect any other significant numbers (potential fields) - but be selective
      const numberPattern = /\b(\d{4,})\b/g;
      const numberMatches = Array.from(smsText.matchAll(numberPattern));
      numberMatches.forEach((match) => {
        const value = match[1];
        // Only add if not already captured in other fields and not too long (avoid duplicates)
        const alreadyCaptured = fields.some(f => f.value.includes(value) || value.includes(f.value));
        // Limit additional fields to avoid clutter
        const additionalFieldsCount = fields.filter(f => f.name.startsWith('field')).length;
        
        if (!alreadyCaptured && additionalFieldsCount < 3 && value.length >= 4 && value.length <= 10) {
          fields.push({ 
            name: `field${fields.length + 1}`,
            value: value,
            type: 'number'
          });
        }
      });
      
      setDetectedFields(fields);
      
      // Auto-generate regex pattern from detected fields
      if (fields.length > 0) {
        const generatedRegex = generateRegexFromFields(smsText, fields);
        console.log('Generated Regex:', generatedRegex);
        console.log('Detected Fields:', fields);
        setTemplateData(prev => ({ ...prev, regexPattern: generatedRegex }));
        toast.success(`✨ Auto-detected ${fields.length} fields! Click "Test Pattern" to verify.`);
      } else {
        toast.warning('Could not auto-detect fields. Please use advanced mode to create regex manually.');
        setShowAdvancedMode(true);
      }
      
    } catch (error) {
      console.error('Error detecting fields:', error);
      toast.error('Error detecting fields. Please use advanced mode.');
      setShowAdvancedMode(true);
    } finally {
      setIsAutoDetecting(false);
    }
  };
  
  // Generate robust and flexible regex pattern from detected fields - Java compatible
  const generateRegexFromFields = (smsText: string, fields: Array<{name: string, value: string, type: string}>) => {
    // Start with case insensitive flag
    let regexPattern = '';
    let currentIndex = 0;
    
    // Sort fields by their position in SMS
    const sortedFields = fields
      .map(field => ({ ...field, index: smsText.indexOf(field.value) }))
      .filter(field => field.index >= 0)
      .sort((a, b) => a.index - b.index);
    
    // If no fields found, return a simple pattern
    if (sortedFields.length === 0) {
      return '.*';
    }
    
    // Helper to escape special regex characters
    const escapeRegex = (str: string): string => {
      return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    };
    
    // Helper to make text flexible but simple
    const makeSimpleFlexible = (text: string): string => {
      // Replace multiple spaces with flexible space pattern
      let flexible = escapeRegex(text);
      flexible = flexible.replace(/\\s+/g, '\\s+');
      flexible = flexible.replace(/\\ /g, '\\s+');
      // Make periods optional
      flexible = flexible.replace(/\\\./g, '\\.?');
      // Make commas optional
      flexible = flexible.replace(/\\,/g, ',?\\s*');
      // Make colons optional with flexible spacing
      flexible = flexible.replace(/\\:/g, ':?\\s*');
      return flexible;
    };
    
    for (let i = 0; i < sortedFields.length; i++) {
      const field = sortedFields[i];
      
      // Add text between current position and field
      if (field.index > currentIndex) {
        const betweenText = smsText.substring(currentIndex, field.index);
        const flexibleText = makeSimpleFlexible(betweenText);
        regexPattern += flexibleText;
      }
      
      // Add named capture group for the field - simplified patterns
      let pattern = '';
      switch (field.type) {
        case 'currency':
          // Simple amount pattern: digits with optional comma and decimal
          pattern = `(?<${field.name}>\\d[\\d,]*(?:\\.\\d+)?)`;
          break;
        case 'account':
          // Account pattern: X's and digits with optional separators
          pattern = `(?<${field.name}>[X\\d]+[\\d\\-\\s]*)`;
          break;
        case 'date':
          // Simple date pattern: flexible separators
          pattern = `(?<${field.name}>\\d{1,2}[\\-\\/\\.][A-Za-z0-9]{2,3}[\\-\\/\\.]?[A-Za-z0-9]{0,4})`;
          break;
        case 'reference':
          // Reference pattern: alphanumeric
          pattern = `(?<${field.name}>[A-Z0-9]{4,})`;
          break;
        case 'card':
          // Card pattern: X's and digits
          pattern = `(?<${field.name}>[X\\d\\s\\*]+)`;
          break;
        case 'text':
          // Text pattern: letters and spaces
          pattern = `(?<${field.name}>[A-Za-z0-9][A-Za-z0-9\\s\\-\\.@]{1,50})`;
          break;
        case 'number':
          // Number pattern
          pattern = `(?<${field.name}>\\d+)`;
          break;
        default:
          pattern = `(?<${field.name}>[^\\s]+)`;
      }
      
      regexPattern += pattern;
      currentIndex = field.index + field.value.length;
      
      // Add flexible spacing after each field (except the last one)
      if (i < sortedFields.length - 1) {
        regexPattern += '\\s*';
      }
    }
    
    // Add flexible remaining text after last field
    if (currentIndex < smsText.length) {
      const remainingText = smsText.substring(currentIndex);
      const flexibleText = makeSimpleFlexible(remainingText);
      regexPattern += flexibleText;
    }
    
    // Add trailing matcher for any extra content
    regexPattern += '.*';
    
    return regexPattern;
  };
  

  const handleTestRegex = async () => {
    if (!templateData.regexPattern || !templateData.sampleSms) {
      toast.error('Please provide regex pattern and sample SMS');
      return;
    }

    setTestLoading(true);
    try {
      // Clean up the regex pattern before sending
      let cleanPattern = templateData.regexPattern.trim();
      
      console.log('Testing regex pattern:', cleanPattern);
      console.log('Against SMS:', templateData.sampleSms);
      
      const result = await makerService.testRegex(
        cleanPattern,
        templateData.sampleSms
      );
      
      console.log('Test Result:', result);
      setTestResult(result);
      
      if (result.matchStatus === 'MATCHED') {
        toast.success(`✨ Pattern matched! Extracted ${Object.keys(result.extractedFields || {}).length} fields.`);
      } else {
        // Check if error is due to invalid field names
        if (result.invalidFields && result.invalidFields.length > 0) {
          toast.error(
            `Invalid field names detected: ${result.invalidFields.join(', ')}`,
            { duration: 5000 }
          );
        } else {
          toast.error('Pattern did not match. Check the error details below.');
        }
        console.error('Pattern failed:', result.message);
      }
    } catch (error: any) {
      console.error('Error testing pattern:', error);
      const errorMessage = error?.response?.data?.message || error?.message || 'Error testing pattern. Please check your regex syntax.';
      setTestResult({
        matchStatus: 'PARSE_FAILED',
        message: errorMessage,
        extractedFields: {}
      });
      toast.error('Error testing pattern');
    } finally {
      setTestLoading(false);
    }
  };

  const handleSaveTemplate = async () => {
    if (!templateData.bankName || !templateData.senderAddress || 
        !templateData.regexPattern || !templateData.sampleSms) {
      toast.error('Please fill in all required fields');
      return;
    }

    // Ensure regex pattern was tested successfully
    if (!testResult || testResult.matchStatus !== 'MATCHED') {
      toast.error('Please test the regex pattern successfully before saving');
      return;
    }

    setSubmitTemplateLoading(true);
    try {
      // Create template
      const createdTemplate = await makerService.createTemplate(templateData);
      toast.success('Template created successfully! 🎉');
      
      // Submit template for approval
      if (createdTemplate.id) {
        await makerService.submitTemplate(createdTemplate.id);
        toast.success('Template submitted for approval! ✅');
      }
      
      // Reset form
      setShowTemplateCreation(false);
      setTemplateData({
        bankName: '',
        senderAddress: '',
        templateType: 'DEBIT',
        regexPattern: '',
        sampleSms: '',
      });
      setTestResult(null);
    } catch (error) {
      // Error handled by interceptor
    } finally {
      setSubmitTemplateLoading(false);
    }
  };

  const getStatusIcon = (status: string) => {
    switch (status) {
      case 'PENDING':
        return <Clock className="w-4 h-4" />;
      case 'APPROVED':
        return <CheckCircle2 className="w-4 h-4" />;
      case 'REJECTED':
        return <XCircle className="w-4 h-4" />;
      default:
        return null;
    }
  };

  return (
    <div className="space-y-6">
      <motion.div
        initial={{ opacity: 0, y: -20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5 }}
      >
        <h1 className="text-3xl font-bold text-gradient">Maker Dashboard</h1>
        <p className="text-gray-600 dark:text-gray-300 mt-2 font-medium">Parse SMS and submit for approval</p>
      </motion.div>

      {/* SMS Parse Form */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5, delay: 0.1 }}
        className="glass-effect rounded-2xl p-8"
      >
        <div className="flex items-center gap-3 mb-6">
          <div className="bg-gradient-to-br from-primary-500 to-emerald-500 p-3 rounded-xl shadow-lg">
            <Sparkles className="w-6 h-6 text-white" />
          </div>
          <div>
            <h2 className="text-2xl font-bold text-gray-900 dark:text-white">Parse SMS</h2>
            <p className="text-sm text-gray-600 dark:text-gray-400">Extract transaction details from SMS</p>
          </div>
        </div>
        
        <div className="space-y-5">
          <div>
            <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">
              Sender Address
            </label>
            <input
              type="text"
              value={senderAddress}
              onChange={(e) => setSenderAddress(e.target.value)}
              className="w-full px-4 py-3 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 transition-all duration-300 outline-none text-gray-900 dark:text-white placeholder:text-gray-500"
              placeholder="e.g., AD-HDFCBK"
            />
          </div>

          <div>
            <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">
              SMS Text
            </label>
            <textarea
              value={rawSms}
              onChange={(e) => setRawSms(e.target.value)}
              rows={5}
              className="w-full px-4 py-3 bg-white dark:bg-gray-800 border-2 border-gray-300 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-primary-500 focus:border-primary-500 transition-all duration-300 outline-none resize-none text-gray-900 dark:text-white placeholder:text-gray-500"
              placeholder="Paste your banking SMS here..."
            />
          </div>

          <motion.button
            whileHover={{ scale: 1.02 }}
            whileTap={{ scale: 0.98 }}
            onClick={handleParseSMS}
            disabled={loading}
            className="btn-primary flex items-center justify-center space-x-2 w-full"
          >
            {loading ? (
              <>
                <motion.div
                  animate={{ rotate: 360 }}
                  transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                  className="w-5 h-5 border-2 border-white border-t-transparent rounded-full"
                />
                <span>Parsing...</span>
              </>
            ) : (
              <>
                <Send className="w-5 h-5" />
                <span>Parse SMS</span>
              </>
            )}
          </motion.button>
        </div>

        {/* Parsed Result */}
        <AnimatePresence>
          {parsedResult && (
            <motion.div
              initial={{ opacity: 0, height: 0 }}
              animate={{ opacity: 1, height: 'auto' }}
              exit={{ opacity: 0, height: 0 }}
              transition={{ duration: 0.3 }}
              className="mt-6 border-t-2 border-gray-200 pt-6"
            >
              <h3 className="text-lg font-bold text-gray-800 dark:text-white mb-4">Parsed Result</h3>
              
              {parsedResult.matchStatus === 'MATCHED' ? (
                <div className="space-y-4">
                  {/* Show matched regex info */}
                  {parsedResult.matchedRegex && (
                    <div className="bg-blue-50 dark:bg-blue-900/20 border-2 border-blue-200 dark:border-blue-700/50 rounded-xl p-4">
                      <div className="flex items-center gap-2 mb-3">
                        <div className="bg-blue-600 text-white px-3 py-1 rounded-lg text-xs font-bold shadow-lg">
                          MATCHED REGEX
                        </div>
                        {parsedResult.bankName && (
                          <span className="text-blue-700 dark:text-blue-300 font-semibold text-sm">
                            {parsedResult.bankName}
                          </span>
                        )}
                      </div>
                      <div className="bg-white dark:bg-gray-800 rounded-lg p-4 font-mono text-xs text-gray-800 dark:text-gray-300 overflow-x-auto border border-blue-200 dark:border-blue-800">
                        {parsedResult.matchedRegex}
                      </div>
                    </div>
                  )}
                  
                  <div className="bg-gradient-to-r from-green-50 to-emerald-50 dark:from-green-900/20 dark:to-emerald-900/20 border-2 border-green-300 dark:border-green-700/50 rounded-xl p-5">
                    <div className="flex items-start gap-3">
                      <CheckCircle2 className="w-6 h-6 text-green-600 dark:text-green-400 flex-shrink-0 mt-0.5" />
                      <div>
                        <p className="text-green-800 dark:text-green-300 font-bold text-lg mb-1">
                          Successfully Parsed!
                        </p>
                        <p className="text-green-700 dark:text-green-400 text-sm">
                          Extracted {Object.keys(parsedResult.extractedFields || {}).length} fields from the SMS
                        </p>
                      </div>
                    </div>
                  </div>
                  
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                    {Object.entries(parsedResult.extractedFields || {}).map(([key, value], index) => (
                      <motion.div
                        key={key}
                        initial={{ opacity: 0, x: -20 }}
                        animate={{ opacity: 1, x: 0 }}
                        transition={{ delay: index * 0.1 }}
                        className="bg-white dark:bg-gray-800 p-4 rounded-xl border-2 border-primary-200 dark:border-primary-700/50 hover:border-primary-400 dark:hover:border-primary-500 shadow-md hover:shadow-xl transition-all duration-300"
                      >
                        <div className="text-xs font-bold text-primary-600 dark:text-primary-400 uppercase tracking-wider mb-1">{key}</div>
                        <div className="text-lg font-bold text-gray-900 dark:text-white">{String(value)}</div>
                      </motion.div>
                    ))}
                  </div>
                </div>
              ) : parsedResult.matchStatus === 'NO_TEMPLATE_FOUND' ? (
                <motion.div
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  className="space-y-4"
                >
                  <div className="bg-yellow-50 dark:bg-yellow-900/20 border-2 border-yellow-300 dark:border-yellow-700/50 rounded-xl p-4">
                    <p className="text-yellow-800 dark:text-yellow-300 font-medium mb-3">{parsedResult.message}</p>
                    <p className="text-yellow-700 dark:text-yellow-400 text-sm">
                      No active template exists for this sender address. Would you like to create one?
                    </p>
                  </div>
                  <motion.button
                    whileHover={{ scale: 1.02 }}
                    whileTap={{ scale: 0.98 }}
                    onClick={handleCreateTemplate}
                    className="flex items-center space-x-2 bg-gradient-to-r from-blue-600 to-indigo-600 text-white px-6 py-3 rounded-xl font-semibold shadow-lg hover:shadow-xl transition-all duration-300"
                  >
                    <Plus className="w-5 h-5" />
                    <span>Create New Template</span>
                  </motion.button>
                </motion.div>
              ) : parsedResult.matchStatus === 'PARSE_FAILED' ? (
                <motion.div
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  className="space-y-4"
                >
                  <div className="bg-orange-50 dark:bg-orange-900/20 border-2 border-orange-300 dark:border-orange-700/50 rounded-xl p-4">
                    <p className="text-orange-800 dark:text-orange-300 font-medium mb-3">⚠️ No Matching Template Found</p>
                    <p className="text-orange-700 dark:text-orange-400 text-sm mb-2">
                      {parsedResult.message}
                    </p>
                    <p className="text-orange-700 dark:text-orange-400 text-sm">
                      This SMS format is different from existing templates for this sender. Would you like to create an additional template?
                    </p>
                  </div>
                  <motion.button
                    whileHover={{ scale: 1.02 }}
                    whileTap={{ scale: 0.98 }}
                    onClick={handleCreateTemplate}
                    className="flex items-center space-x-2 bg-gradient-to-r from-blue-600 to-indigo-600 text-white px-6 py-3 rounded-xl font-semibold shadow-lg hover:shadow-xl transition-all duration-300"
                  >
                    <Plus className="w-5 h-5" />
                    <span>Create Additional Template</span>
                  </motion.button>
                </motion.div>
              ) : (
                <motion.div
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  className="bg-yellow-50 dark:bg-yellow-900/20 border-2 border-yellow-300 dark:border-yellow-700/50 rounded-xl p-4 text-yellow-800 dark:text-yellow-300 font-medium"
                >
                  {parsedResult.message}
                </motion.div>
              )}
            </motion.div>
          )}
        </AnimatePresence>
      </motion.div>

      {/* User Template Requests (Notifications from Users) */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5, delay: 0.15 }}
        className="glass-effect rounded-2xl p-8"
      >
        <div className="flex items-center gap-3 mb-6">
          <div className="bg-gradient-to-br from-amber-500 to-orange-500 p-3 rounded-xl shadow-lg">
            <Bell className="w-6 h-6 text-white" />
          </div>
          <div>
            <h2 className="text-2xl font-bold text-gray-900 dark:text-white">User Template Requests</h2>
            <p className="text-sm text-gray-600 dark:text-gray-400">Requests from users for new SMS templates — click to view SMS & sender</p>
          </div>
        </div>
        <div className="space-y-3">
          {!regexRequests?.length ? (
            <p className="text-gray-500 dark:text-gray-300 text-center py-8">No template requests from users yet</p>
          ) : (
            regexRequests.map((req: { id?: number; senderAddress?: string; sampleSms?: string; bankName?: string; requestedBy?: string; requestedAt?: string; status?: string; notes?: string }, index: number) => {
              const isExpanded = expandedRegexRequests.has(req.id ?? 0);
              const toggle = () => {
                setExpandedRegexRequests((prev) => {
                  const next = new Set(prev);
                  if (isExpanded) next.delete(req.id ?? 0);
                  else next.add(req.id ?? 0);
                  return next;
                });
              };
              return (
                <motion.div
                  key={req.id ?? index}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: index * 0.05 }}
                  className="card-effect overflow-hidden"
                >
                  <div
                    onClick={toggle}
                    className="flex justify-between items-center p-6 cursor-pointer hover:bg-gray-50 dark:hover:bg-gray-800/50 transition-colors"
                  >
                    <div className="flex items-center gap-3">
                      <div className="bg-amber-100 dark:bg-amber-900/30 p-2 rounded-lg">
                        <MessageSquare className="w-5 h-5 text-amber-600 dark:text-amber-400" />
                      </div>
                      <div>
                        <p className="font-semibold text-gray-900 dark:text-white">
                          {req.senderAddress || 'Unknown sender'}
                        </p>
                        <p className="text-sm text-gray-500 dark:text-gray-400">
                          {req.requestedBy ? `Requested by ${req.requestedBy}` : '—'} · {req.requestedAt ? new Date(req.requestedAt).toLocaleString() : ''}
                        </p>
                      </div>
                    </div>
                    <div className="flex items-center gap-2">
                      {req.status && (
                        <span className={`px-2 py-1 text-xs font-semibold rounded-lg ${
                          req.status === 'PENDING' ? 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-400' :
                          req.status === 'FULFILLED' ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400' :
                          'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-400'
                        }`}>
                          {req.status}
                        </span>
                      )}
                      <motion.div animate={{ rotate: isExpanded ? 180 : 0 }} transition={{ duration: 0.2 }}>
                        <ChevronDown className="w-5 h-5 text-gray-400 dark:text-gray-500" />
                      </motion.div>
                    </div>
                  </div>
                  <AnimatePresence>
                    {isExpanded && (
                      <motion.div
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: 'auto', opacity: 1 }}
                        exit={{ height: 0, opacity: 0 }}
                        transition={{ duration: 0.3 }}
                        className="border-t-2 border-gray-200 dark:border-gray-700"
                      >
                        <div className="p-5 bg-gray-50 dark:bg-gray-800/50 space-y-4">
                          <div className="flex items-center gap-2">
                            <AtSign className="w-4 h-4 text-amber-600 dark:text-amber-400" />
                            <span className="text-xs font-semibold text-amber-700 dark:text-amber-400 uppercase tracking-wide">Sender</span>
                          </div>
                          <p className="font-mono text-sm text-gray-800 dark:text-gray-200 bg-white dark:bg-gray-800 px-3 py-2 rounded-lg border border-gray-200 dark:border-gray-700">
                            {req.senderAddress || '—'}
                          </p>
                          <div className="flex items-center gap-2">
                            <MessageSquare className="w-4 h-4 text-amber-600 dark:text-amber-400" />
                            <span className="text-xs font-semibold text-amber-700 dark:text-amber-400 uppercase tracking-wide">Sample SMS</span>
                          </div>
                          <p className="text-sm text-gray-800 dark:text-gray-200 bg-white dark:bg-gray-800 px-3 py-3 rounded-lg border border-gray-200 dark:border-gray-700 whitespace-pre-wrap break-words">
                            {req.sampleSms || '—'}
                          </p>
                          {req.bankName && (
                            <p className="text-xs text-gray-600 dark:text-gray-400">
                              <span className="font-semibold">Bank:</span> {req.bankName}
                            </p>
                          )}
                          {req.notes && (
                            <p className="text-xs text-gray-600 dark:text-gray-400">
                              <span className="font-semibold">Notes:</span> {req.notes}
                            </p>
                          )}
                          <motion.button
                            whileHover={{ scale: 1.02 }}
                            whileTap={{ scale: 0.98 }}
                            onClick={(e) => {
                              e.stopPropagation();
                              handleCreateTemplateFromRequest({
                                senderAddress: req.senderAddress || '',
                                sampleSms: req.sampleSms || '',
                                bankName: req.bankName,
                              });
                            }}
                            className="flex items-center gap-2 bg-gradient-to-r from-amber-500 to-orange-500 text-white px-4 py-2.5 rounded-xl font-semibold shadow-lg hover:shadow-xl transition-all"
                          >
                            <Plus className="w-4 h-4" />
                            Create template from this
                          </motion.button>
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </motion.div>
              );
            })
          )}
        </div>
      </motion.div>

      {/* Template Creation Form - Smart Mode */}
      <AnimatePresence>
        {showTemplateCreation && (
          <motion.div
            initial={{ opacity: 0, y: 20 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -20 }}
            transition={{ duration: 0.5 }}
            className="glass-effect rounded-2xl shadow-xl p-6 border border-white/20"
          >
            <div className="flex items-center justify-between mb-6">
              <div className="flex items-center gap-3">
                <div className="bg-gradient-to-r from-blue-500 to-indigo-500 p-2 rounded-lg">
                  <Sparkles className="w-5 h-5 text-white" />
                </div>
                <div>
                  <h2 className="text-xl font-bold text-gray-800 dark:text-white">Smart Template Creator</h2>
                  <p className="text-xs text-gray-600 dark:text-gray-400">Auto-generates Java-compatible regex patterns</p>
                </div>
              </div>
              <div className="flex items-center gap-2">
                <button
                  onClick={() => {
                    // Load example SMS
                    const exampleSMS = 'Dear Customer, Your Account XX7890 is debited for INR 1250.00 on 15-Jan-26. Avl Bal: INR 18500.00';
                    setTemplateData({
                      bankName: 'Example Bank',
                      senderAddress: 'EX-BANK',
                      templateType: 'DEBIT',
                      regexPattern: '',
                      sampleSms: exampleSMS,
                    });
                    handleAutoDetectFields(exampleSMS);
                    toast.info('Loaded example SMS - try testing the pattern!');
                  }}
                  className="text-xs bg-indigo-100 dark:bg-indigo-900/30 text-indigo-700 dark:text-indigo-300 px-3 py-1.5 rounded-lg font-semibold hover:bg-indigo-200 dark:hover:bg-indigo-800/50 transition-all border border-indigo-200 dark:border-indigo-700"
                >
                  Load Example
                </button>
                <button
                  onClick={() => {
                    setShowTemplateCreation(false);
                    setTestResult(null);
                    setDetectedFields([]);
                    setShowAdvancedMode(false);
                  }}
                  className="text-gray-500 hover:text-gray-700 font-bold text-xl"
                >
                  ×
                </button>
              </div>
            </div>

            <div className="space-y-5">
              {/* Basic Information */}
              <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                <div>
                  <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">
                    Bank Name <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="text"
                    value={templateData.bankName}
                    onChange={(e) => setTemplateData({ ...templateData, bankName: e.target.value })}
                    className="w-full px-4 py-3 bg-white/70 dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-all duration-300 outline-none text-gray-900 dark:text-white placeholder:text-gray-500"
                    placeholder="e.g., HDFC, ICICI, SBI"
                  />
                </div>

                <div>
                  <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">
                    Sender Address <span className="text-red-500">*</span>
                  </label>
                  <input
                    type="text"
                    value={templateData.senderAddress}
                    onChange={(e) => setTemplateData({ ...templateData, senderAddress: e.target.value })}
                    className="w-full px-4 py-3 bg-white/70 dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-all duration-300 outline-none text-gray-900 dark:text-white placeholder:text-gray-500"
                    placeholder="e.g., AD-HDFCBK"
                  />
                </div>
              </div>

              <div>
                <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">
                  Template Type <span className="text-red-500">*</span>
                </label>
                <select
                  value={templateData.templateType}
                  onChange={(e) => setTemplateData({ ...templateData, templateType: e.target.value })}
                  className="w-full px-4 py-3 bg-white/70 dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-all duration-300 outline-none text-gray-900 dark:text-white"
                >
                  <option value="DEBIT">DEBIT</option>
                  <option value="CREDIT">CREDIT</option>
                  <option value="BILL">BILL</option>
                  <option value="OTHER">OTHER</option>
                </select>
              </div>

              {/* Sample SMS with Auto-Detection */}
              <div>
                <div className="flex justify-between items-center mb-2">
                  <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300">
                    Sample SMS <span className="text-red-500">*</span>
                  </label>
                  <button
                    onClick={() => handleAutoDetectFields(templateData.sampleSms)}
                    disabled={isAutoDetecting || !templateData.sampleSms}
                    className="text-xs bg-gradient-to-r from-indigo-500 to-purple-500 text-white px-3 py-1 rounded-lg font-semibold hover:shadow-lg disabled:opacity-50 transition-all"
                  >
                    {isAutoDetecting ? 'Detecting...' : '✨ Auto-Detect Fields'}
                  </button>
                </div>
                <textarea
                  value={templateData.sampleSms}
                  onChange={(e) => {
                    setTemplateData({ ...templateData, sampleSms: e.target.value });
                    // Reset fields when SMS changes
                    if (detectedFields.length > 0) {
                      setDetectedFields([]);
                      setTemplateData(prev => ({ ...prev, regexPattern: '' }));
                      setTestResult(null);
                    }
                  }}
                  rows={3}
                  className="w-full px-4 py-3 bg-white/70 dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-all duration-300 outline-none resize-none text-gray-900 dark:text-white placeholder:text-gray-500"
                  placeholder="Paste the sample SMS here..."
                />
                <div className="flex items-start gap-2 mt-2 p-3 bg-blue-50 dark:bg-blue-900/20 rounded-lg border-2 border-blue-200 dark:border-blue-700/50">
                  <div className="text-blue-600 dark:text-blue-400 text-xs mt-0.5">ℹ️</div>
                  <p className="text-xs text-blue-800 dark:text-blue-300">
                    <strong>How it works:</strong> Paste your SMS → Click "Auto-Detect Fields" → Review detected fields → Click "Test Pattern" to validate → If successful, "Save & Submit"
                  </p>
                </div>
              </div>

              {/* Auto-Detected Fields */}
              <AnimatePresence>
                {detectedFields.length > 0 && (
                  <motion.div
                    initial={{ opacity: 0, height: 0 }}
                    animate={{ opacity: 1, height: 'auto' }}
                    exit={{ opacity: 0, height: 0 }}
                    className="bg-gradient-to-r from-green-50 to-emerald-50 dark:from-green-900/20 dark:to-emerald-900/20 border-2 border-green-300 dark:border-green-700/50 rounded-xl p-4"
                  >
                    <div className="flex items-center gap-2 mb-3">
                      <Sparkles className="w-4 h-4 text-green-600 dark:text-green-400" />
                      <h3 className="text-sm font-bold text-green-800 dark:text-green-300">
                        Auto-Detected {detectedFields.length} Fields
                      </h3>
                    </div>
                    
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-2">
                      {detectedFields.map((field, index) => (
                        <motion.div
                          key={index}
                          initial={{ opacity: 0, x: -20 }}
                          animate={{ opacity: 1, x: 0 }}
                          transition={{ delay: index * 0.05 }}
                          className="bg-white dark:bg-gray-800 rounded-lg p-3 border-2 border-green-200 dark:border-green-700"
                        >
                          <div className="flex justify-between items-start gap-2">
                            <div className="flex-1">
                              <input
                                type="text"
                                value={field.name}
                                onChange={(e) => {
                                  const newFields = [...detectedFields];
                                  newFields[index].name = e.target.value;
                                  setDetectedFields(newFields);
                                  // Regenerate regex
                                  const newRegex = generateRegexFromFields(templateData.sampleSms, newFields);
                                  setTemplateData(prev => ({ ...prev, regexPattern: newRegex }));
                                }}
                                className="text-xs font-bold text-blue-600 dark:text-blue-400 uppercase tracking-wide bg-transparent border-b-2 border-blue-300 dark:border-blue-600 focus:border-blue-500 dark:focus:border-blue-400 outline-none w-full mb-1"
                                placeholder="Field name"
                              />
                              <div className="text-sm font-semibold text-gray-800 dark:text-gray-200">{field.value}</div>
                              <div className="text-xs text-gray-500 dark:text-gray-400 mt-1">Type: {field.type}</div>
                            </div>
                            <button
                              onClick={() => {
                                const newFields = detectedFields.filter((_, i) => i !== index);
                                setDetectedFields(newFields);
                                // Regenerate regex
                                const newRegex = generateRegexFromFields(templateData.sampleSms, newFields);
                                setTemplateData(prev => ({ ...prev, regexPattern: newRegex }));
                              }}
                              className="text-red-500 dark:text-red-400 hover:text-red-700 dark:hover:text-red-300 text-sm font-bold"
                            >
                              ×
                            </button>
                          </div>
                        </motion.div>
                      ))}
                    </div>
                    
                    <div className="space-y-2 mt-3">
                      <p className="text-xs text-green-700 dark:text-green-400">
                        ✓ <strong>Flexible regex pattern auto-generated!</strong> This pattern can handle variations in spacing, punctuation, and formatting from the same bank.
                      </p>
                      <details className="text-xs">
                        <summary className="cursor-pointer text-blue-600 dark:text-blue-400 hover:text-blue-800 dark:hover:text-blue-300 font-medium">
                          View generated regex pattern
                        </summary>
                        <div className="mt-2 bg-white dark:bg-gray-800 rounded-lg p-3 border-2 border-green-200 dark:border-green-700">
                          <code className="text-xs break-all text-gray-700 dark:text-gray-300 font-mono">
                            {templateData.regexPattern}
                          </code>
                        </div>
                      </details>
                      <p className="text-xs text-gray-600 dark:text-gray-400">
                        You can edit field names above, test the pattern, or switch to advanced mode for manual editing.
                      </p>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>

              {/* Toggle Advanced Mode */}
              <div className="flex items-center justify-between bg-gray-50 dark:bg-gray-800/50 rounded-xl p-4 border-2 border-gray-200 dark:border-gray-700">
                <div>
                  <p className="text-sm font-semibold text-gray-800 dark:text-white">Advanced Mode</p>
                  <p className="text-xs text-gray-600 dark:text-gray-400">Manually edit the regex pattern</p>
                </div>
                <button
                  onClick={() => setShowAdvancedMode(!showAdvancedMode)}
                  className={`px-4 py-2 rounded-lg font-semibold text-sm transition-all shadow-lg ${
                    showAdvancedMode 
                      ? 'bg-blue-600 hover:bg-blue-700 text-white' 
                      : 'bg-gray-200 dark:bg-gray-700 text-gray-700 dark:text-gray-200 hover:bg-gray-300 dark:hover:bg-gray-600'
                  }`}
                >
                  {showAdvancedMode ? 'Hide' : 'Show'} Regex
                </button>
              </div>

              {/* Advanced Mode - Manual Regex Editing */}
              <AnimatePresence>
                {showAdvancedMode && (
                  <motion.div
                    initial={{ opacity: 0, height: 0 }}
                    animate={{ opacity: 1, height: 'auto' }}
                    exit={{ opacity: 0, height: 0 }}
                  >
                    <div>
                      <label className="block text-sm font-semibold text-gray-700 dark:text-gray-300 mb-2">
                        Regex Pattern <span className="text-red-500">*</span>
                      </label>
                      <textarea
                        value={templateData.regexPattern}
                        onChange={(e) => setTemplateData({ ...templateData, regexPattern: e.target.value })}
                        rows={5}
                        className="w-full px-4 py-3 bg-white/70 dark:bg-gray-800 border-2 border-gray-200 dark:border-gray-700 rounded-xl focus:ring-2 focus:ring-blue-500 focus:border-blue-500 transition-all duration-300 outline-none resize-none font-mono text-sm text-gray-900 dark:text-white placeholder:text-gray-500"
                        placeholder="Example: (?i)debited\\s+for\\s+(?<currency>[A-Z]{3})\\s+(?<amount>[\\d,.]+)"
                      />
                      <details className="text-xs text-gray-500 dark:text-gray-400 mt-2">
                        <summary className="cursor-pointer font-medium text-gray-600 dark:text-gray-300 hover:text-gray-800 dark:hover:text-gray-100">
                          View regex tips and examples (for advanced editing)
                        </summary>
                        <div className="mt-2 bg-gray-50 dark:bg-gray-800 rounded p-3 space-y-2 border border-gray-200 dark:border-gray-700">
                          <p className="font-semibold text-gray-700 dark:text-gray-300">💡 Use named capturing groups: (?&lt;fieldName&gt;pattern)</p>
                          <p className="text-gray-600 dark:text-gray-400 text-xs mb-2">The auto-generated patterns are flexible and robust. Here are some pattern examples:</p>
                          <div className="space-y-1 font-mono text-xs text-gray-700 dark:text-gray-300">
                            <div><span className="text-blue-600 dark:text-blue-400">Amount (flexible):</span> (?&lt;amount&gt;\\d[\\d,]*\\.?\\d*)</div>
                            <div><span className="text-blue-600 dark:text-blue-400">Date (multiple formats):</span> (?&lt;date&gt;\\d&#123;1,2&#125;[\\-\\/\\.]\\d&#123;1,2&#125;[\\-\\/\\.]\\d&#123;2,4&#125;)</div>
                            <div><span className="text-blue-600 dark:text-blue-400">Account (with masks):</span> (?&lt;accountId&gt;[X\\d\\-\\s]+)</div>
                            <div><span className="text-blue-600 dark:text-blue-400">Balance:</span> (?&lt;balance&gt;\\d[\\d,]*\\.?\\d*)</div>
                            <div><span className="text-blue-600 dark:text-blue-400">Merchant (flexible text):</span> (?&lt;merchant&gt;[A-Za-z][A-Za-z\\s\\-\\.]+?)</div>
                            <div><span className="text-blue-600 dark:text-blue-400">Reference:</span> (?&lt;referenceNumber&gt;[A-Z0-9]+)</div>
                          </div>
                          <p className="text-gray-600 dark:text-gray-400 text-xs mt-2 pt-2 border-t border-gray-200 dark:border-gray-700">
                            <strong>Tips for flexibility:</strong><br/>
                            • Use \\s+ for flexible whitespace<br/>
                            • Use .+? for non-greedy matching<br/>
                            • Make punctuation optional: [.,]?<br/>
                            • Always start with (?i) for case-insensitive matching
                          </p>
                        </div>
                      </details>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>

              {/* Action Buttons */}
              <div className="flex flex-wrap gap-3">
                <motion.button
                  whileHover={{ scale: 1.02 }}
                  whileTap={{ scale: 0.98 }}
                  onClick={handleTestRegex}
                  disabled={testLoading || !templateData.regexPattern || !templateData.sampleSms}
                  className="flex items-center space-x-2 bg-gradient-to-r from-purple-600 to-pink-600 text-white px-6 py-3 rounded-xl font-semibold shadow-lg hover:shadow-xl disabled:opacity-50 disabled:cursor-not-allowed transition-all duration-300"
                >
                  {testLoading ? (
                    <>
                      <motion.div
                        animate={{ rotate: 360 }}
                        transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                        className="w-5 h-5 border-2 border-white border-t-transparent rounded-full"
                      />
                      <span>Testing...</span>
                    </>
                  ) : (
                    <>
                      <TestTube className="w-5 h-5" />
                      <span>Test Pattern</span>
                    </>
                  )}
                </motion.button>

                {testResult && testResult.matchStatus === 'MATCHED' && (
                  <motion.button
                    initial={{ opacity: 0, scale: 0.9 }}
                    animate={{ opacity: 1, scale: 1 }}
                    whileHover={{ scale: 1.02 }}
                    whileTap={{ scale: 0.98 }}
                    onClick={handleSaveTemplate}
                    disabled={submitTemplateLoading}
                    className="flex items-center space-x-2 bg-gradient-to-r from-green-600 to-emerald-600 text-white px-6 py-3 rounded-xl font-semibold shadow-lg hover:shadow-xl disabled:opacity-50 disabled:cursor-not-allowed transition-all duration-300"
                  >
                    {submitTemplateLoading ? (
                      <>
                        <motion.div
                          animate={{ rotate: 360 }}
                          transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                          className="w-5 h-5 border-2 border-white border-t-transparent rounded-full"
                        />
                        <span>Saving...</span>
                      </>
                    ) : (
                      <>
                        <Send className="w-5 h-5" />
                        <span>Save & Submit</span>
                      </>
                    )}
                  </motion.button>
                )}
                
                {!templateData.regexPattern && templateData.sampleSms && (
                  <button
                    onClick={() => handleAutoDetectFields(templateData.sampleSms)}
                    disabled={isAutoDetecting}
                    className="flex items-center space-x-2 bg-blue-100 text-blue-700 px-4 py-2 rounded-xl font-semibold hover:bg-blue-200 disabled:opacity-50 transition-all"
                  >
                    <Sparkles className="w-4 h-4" />
                    <span>Generate Pattern</span>
                  </button>
                )}
              </div>

              {/* Test Result */}
              <AnimatePresence>
                {testResult && (
                  <motion.div
                    initial={{ opacity: 0, height: 0 }}
                    animate={{ opacity: 1, height: 'auto' }}
                    exit={{ opacity: 0, height: 0 }}
                    transition={{ duration: 0.3 }}
                    className="border-t-2 border-gray-200 dark:border-gray-700 pt-5"
                  >
                    <h3 className="text-lg font-bold text-gray-800 dark:text-white mb-4">Test Result</h3>
                    
                    {testResult.matchStatus === 'MATCHED' ? (
                      <div className="space-y-3">
                        <div className="bg-green-50 dark:bg-green-900/20 border-2 border-green-300 dark:border-green-700/50 rounded-xl p-4 text-green-800 dark:text-green-300 font-medium mb-4">
                          ✓ Pattern matched successfully! Extracted {Object.keys(testResult.extractedFields || {}).length} fields:
                        </div>
                        
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                          {Object.entries(testResult.extractedFields || {}).map(([key, value], index) => (
                            <motion.div
                              key={key}
                              initial={{ opacity: 0, x: -20 }}
                              animate={{ opacity: 1, x: 0 }}
                              transition={{ delay: index * 0.1 }}
                              className="bg-white dark:bg-gray-800 p-4 rounded-xl border-2 border-blue-200 dark:border-blue-700/50 hover:border-blue-400 dark:hover:border-blue-500 shadow-md hover:shadow-lg transition-all duration-300"
                            >
                              <div className="text-xs font-bold text-blue-600 dark:text-blue-400 uppercase tracking-wider mb-1">{key}</div>
                              <div className="text-base font-bold text-gray-900 dark:text-white">{String(value)}</div>
                            </motion.div>
                          ))}
                        </div>
                      </div>
                    ) : (
                      <div className="space-y-4">
                        <div className="bg-red-50 dark:bg-red-900/20 border-2 border-red-300 dark:border-red-700/50 rounded-xl p-4">
                          <div className="text-red-800 dark:text-red-300 font-bold mb-2">❌ Pattern Test Failed</div>
                          <div className="text-red-700 dark:text-red-400 text-sm whitespace-pre-line mb-3">
                            {testResult.message}
                          </div>
                          
                          {/* Show the pattern that failed */}
                          <details className="mb-3">
                            <summary className="cursor-pointer text-red-600 hover:text-red-800 text-xs font-medium">
                              View pattern that was tested
                            </summary>
                            <div className="mt-2 bg-white dark:bg-gray-800 rounded p-3 border-2 border-red-200 dark:border-red-700">
                              <code className="text-xs break-all text-gray-700 dark:text-gray-300 font-mono">
                                {templateData.regexPattern}
                              </code>
                            </div>
                          </details>
                          
                          <div className="flex gap-2">
                            <button
                              onClick={() => handleAutoDetectFields(templateData.sampleSms)}
                              disabled={isAutoDetecting}
                              className="text-sm bg-blue-600 hover:bg-blue-700 dark:bg-blue-500 dark:hover:bg-blue-600 text-white px-4 py-2 rounded-lg font-semibold disabled:opacity-50 transition-all shadow-lg"
                            >
                              {isAutoDetecting ? 'Regenerating...' : '🔄 Regenerate Pattern'}
                            </button>
                            <button
                              onClick={() => setShowAdvancedMode(true)}
                              className="text-sm bg-gray-600 hover:bg-gray-700 dark:bg-gray-500 dark:hover:bg-gray-600 text-white px-4 py-2 rounded-lg font-semibold transition-all shadow-lg"
                            >
                              Edit Manually
                            </button>
                          </div>
                        </div>
                        
                        {/* Enhanced error display for invalid field names */}
                        {testResult.invalidFields && testResult.invalidFields.length > 0 && (
                          <div className="bg-red-50 dark:bg-red-900/20 border-2 border-red-300 dark:border-red-700/50 rounded-lg p-4">
                            <h4 className="font-bold text-red-800 dark:text-red-300 mb-3 flex items-center gap-2">
                              <AlertTriangle className="w-5 h-5" />
                              Invalid Field Names Detected
                            </h4>
                            <div className="space-y-2">
                              {testResult.invalidFields.map((field: string, idx: number) => (
                                <div key={field} className="bg-white dark:bg-gray-800 p-3 rounded border border-red-200 dark:border-red-700">
                                  <p className="text-red-700 dark:text-red-400 font-semibold">
                                    ❌ <code className="bg-red-100 dark:bg-red-900/30 px-2 py-1 rounded">{field}</code> is not a standard field name
                                  </p>
                                  {testResult.suggestions && testResult.suggestions[idx] && (
                                    <p className="text-sm text-green-700 dark:text-green-400 mt-2 flex items-center gap-1">
                                      💡 <span className="font-medium">{testResult.suggestions[idx]}</span>
                                    </p>
                                  )}
                                </div>
                              ))}
                            </div>
                            <div className="mt-3 p-3 bg-blue-50 dark:bg-blue-900/20 border border-blue-200 dark:border-blue-700 rounded">
                              <p className="text-sm text-blue-800 dark:text-blue-300">
                                <strong>Tip:</strong> Click "Field Names Guide" button (bottom-right) to see all valid field names.
                              </p>
                            </div>
                          </div>
                        )}
                      </div>
                    )}
                  </motion.div>
                )}
              </AnimatePresence>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* My Submissions */}
      <motion.div
        initial={{ opacity: 0, y: 20 }}
        animate={{ opacity: 1, y: 0 }}
        transition={{ duration: 0.5, delay: 0.2 }}
        className="glass-effect rounded-2xl p-8"
      >
        <div className="flex items-center gap-3 mb-6">
          <div className="bg-gradient-to-br from-primary-500 to-emerald-500 p-3 rounded-xl shadow-lg">
            <FileText className="w-6 h-6 text-white" />
          </div>
          <div>
            <h2 className="text-2xl font-bold text-gray-900 dark:text-white">My Submissions</h2>
            <p className="text-sm text-gray-600 dark:text-gray-400">Track your template and parsed-SMS submissions</p>
          </div>
        </div>
        
        <div className="space-y-3">
          {mySubmissions?.length === 0 ? (
            <p className="text-gray-500 dark:text-gray-300 text-center py-8">No submissions yet</p>
          ) : (
            mySubmissions?.map((sub: any, index: number) => {
              // Get bank name and regex - check both direct fields and templateDetails
              const bankName = sub.submissionType === 'NEW_TEMPLATE' 
                ? sub.templateDetails?.bankName 
                : sub.bankName;
              const regex = sub.submissionType === 'NEW_TEMPLATE'
                ? sub.templateDetails?.regexPattern
                : sub.matchedRegex;
              
              const isExpanded = expandedSubmissions.has(sub.id);
              const hasDetails = bankName || regex;
              
              const toggleExpanded = () => {
                setExpandedSubmissions(prev => {
                  const newSet = new Set(prev);
                  if (isExpanded) {
                    newSet.delete(sub.id);
                  } else {
                    newSet.add(sub.id);
                  }
                  return newSet;
                });
              };
              
              return (
                <motion.div
                  key={sub.id}
                  initial={{ opacity: 0, x: -20 }}
                  animate={{ opacity: 1, x: 0 }}
                  transition={{ delay: index * 0.1 }}
                  className="card-effect overflow-hidden"
                >
                  {/* Header with Type and Status - Clickable */}
                  <div 
                    onClick={hasDetails ? toggleExpanded : undefined}
                    className={`flex justify-between items-center p-6 ${hasDetails ? 'cursor-pointer hover:bg-gray-50 dark:hover:bg-gray-800/50' : ''} transition-colors duration-200`}
                  >
                    <div className="flex items-center gap-4">
                      <div>
                        <span className="font-bold text-lg text-gray-900 dark:text-white">{sub.submissionType}</span>
                        <p className="text-sm text-gray-500 dark:text-gray-400 mt-1">{sub.submittedAt}</p>
                      </div>
                      {hasDetails && (
                        <motion.div
                          animate={{ rotate: isExpanded ? 180 : 0 }}
                          transition={{ duration: 0.2 }}
                        >
                          <ChevronDown className="w-5 h-5 text-gray-400 dark:text-gray-500" />
                        </motion.div>
                      )}
                    </div>
                    <span className={`flex items-center gap-2 px-3 py-1.5 text-sm font-bold rounded-lg ${
                      sub.status === 'PENDING' ? 'bg-yellow-100 dark:bg-yellow-900/30 text-yellow-700 dark:text-yellow-400 border border-yellow-200 dark:border-yellow-700' :
                      sub.status === 'APPROVED' ? 'bg-green-100 dark:bg-green-900/30 text-green-700 dark:text-green-400 border border-green-200 dark:border-green-700' :
                      'bg-red-100 dark:bg-red-900/30 text-red-700 dark:text-red-400 border border-red-200 dark:border-red-700'
                    }`}>
                      {getStatusIcon(sub.status)}
                      {sub.status}
                    </span>
                  </div>
                  
                  {/* Expandable Details Section */}
                  <AnimatePresence>
                    {isExpanded && hasDetails && (
                      <motion.div
                        initial={{ height: 0, opacity: 0 }}
                        animate={{ height: 'auto', opacity: 1 }}
                        exit={{ height: 0, opacity: 0 }}
                        transition={{ duration: 0.3 }}
                        className="border-t-2 border-gray-200 dark:border-gray-700"
                      >
                        <div className="p-5 bg-gray-50 dark:bg-gray-800/50 space-y-4">
                          {/* Bank Name */}
                          {bankName && (
                            <div className="flex items-center gap-2">
                              <span className="text-xs font-semibold text-primary-600 dark:text-primary-400 uppercase tracking-wide min-w-[60px]">Bank:</span>
                              <span className="text-sm font-semibold text-gray-800 dark:text-gray-200 bg-primary-50 dark:bg-primary-900/30 px-3 py-1.5 rounded-lg border border-primary-200 dark:border-primary-700">
                                {bankName}
                              </span>
                            </div>
                          )}
                          
                          {/* Regex Pattern */}
                          {regex && (
                            <div className="bg-gradient-to-r from-gray-50 to-gray-100 dark:from-gray-800 dark:to-gray-900 rounded-lg p-4 border-2 border-gray-200 dark:border-gray-700">
                              <div className="flex items-center gap-2 mb-3">
                                <FileText className="w-4 h-4 text-primary-600 dark:text-primary-400" />
                                <span className="text-xs font-semibold text-primary-600 dark:text-primary-400 uppercase tracking-wide">
                                  Regex Pattern
                                </span>
                              </div>
                              <div className="font-mono text-xs text-gray-700 dark:text-gray-300 overflow-x-auto break-all bg-white dark:bg-gray-950 rounded p-3 border-2 border-gray-200 dark:border-gray-700">
                                {regex}
                              </div>
                            </div>
                          )}
                        </div>
                      </motion.div>
                    )}
                  </AnimatePresence>
                </motion.div>
              );
            })
          )}
        </div>
      </motion.div>
      
      {/* Floating Button to Show Standard Field Names */}
      <motion.button
        initial={{ scale: 0 }}
        animate={{ scale: 1 }}
        whileHover={{ scale: 1.1 }}
        whileTap={{ scale: 0.9 }}
        onClick={() => setShowFieldNamesModal(true)}
        className="fixed bottom-6 right-6 bg-gradient-to-r from-primary-600 to-accent-600 text-white p-4 rounded-full shadow-2xl hover:shadow-3xl transition-all duration-300 z-50 flex items-center gap-2 group"
        title="View Standard Field Names"
      >
        <Info className="w-6 h-6" />
        <span className="max-w-0 overflow-hidden group-hover:max-w-xs transition-all duration-300 whitespace-nowrap font-semibold">
          Field Names Guide
        </span>
      </motion.button>

      {/* Field Names Modal */}
      <AnimatePresence>
        {showFieldNamesModal && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-black/50 backdrop-blur-sm z-50 flex items-center justify-center p-4"
            onClick={() => setShowFieldNamesModal(false)}
          >
            <motion.div
              initial={{ scale: 0.9, opacity: 0 }}
              animate={{ scale: 1, opacity: 1 }}
              exit={{ scale: 0.9, opacity: 0 }}
              className="bg-white dark:bg-gray-900 rounded-2xl shadow-2xl max-w-4xl w-full max-h-[90vh] overflow-hidden"
              onClick={(e) => e.stopPropagation()}
            >
              {/* Modal Header */}
              <div className="bg-gradient-to-r from-blue-600 to-indigo-600 text-white p-6 flex items-center justify-between">
                <div className="flex items-center gap-3">
                  <Shield className="w-8 h-8" />
                  <div>
                    <h2 className="text-2xl font-bold">Standard Field Names</h2>
                    <p className="text-blue-100 text-sm">64 approved field names for regex templates</p>
                  </div>
                </div>
                <button
                  onClick={() => setShowFieldNamesModal(false)}
                  className="p-2 hover:bg-white/20 rounded-lg transition-colors"
                >
                  <XCircle className="w-6 h-6" />
                </button>
              </div>

              {/* Modal Content */}
              <div className="p-6 overflow-y-auto max-h-[calc(90vh-120px)]">
                {!fieldNamesGuide ? (
                  <div className="flex items-center justify-center py-12">
                    <motion.div
                      animate={{ rotate: 360 }}
                      transition={{ duration: 1, repeat: Infinity, ease: "linear" }}
                      className="w-12 h-12 border-4 border-blue-200 border-t-blue-600 rounded-full"
                    />
                  </div>
                ) : (
                  <>
                    <div className="bg-yellow-50 dark:bg-yellow-900/20 border border-yellow-300 dark:border-yellow-700 p-4 rounded-lg mb-6">
                      <p className="font-bold text-yellow-800 dark:text-yellow-300 flex items-center gap-2">
                        <AlertTriangle className="w-5 h-5" />
                        Important: Use Only These Field Names
                      </p>
                      <p className="text-sm text-yellow-700 dark:text-yellow-400 mt-2">
                        All field names in your regex patterns MUST be from this list. Using non-standard names will prevent template submission.
                      </p>
                    </div>

                    <div className="space-y-4">
                      {Object.entries(fieldNamesGuide.categories || {}).map(([category, fields]) => (
                        <div key={category} className="bg-gray-50 dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-4">
                          <h3 className="font-bold text-gray-800 dark:text-gray-200 mb-3 flex items-center gap-2">
                            <div className="w-2 h-2 bg-blue-600 rounded-full"></div>
                            {category}
                          </h3>
                          <div className="flex flex-wrap gap-2">
                            {(fields as string[]).map(field => (
                              <code 
                                key={field}
                                className="bg-white dark:bg-gray-900 px-3 py-2 rounded-lg text-sm text-blue-600 dark:text-blue-400 font-semibold border border-blue-200 dark:border-blue-700 hover:border-blue-400 dark:hover:border-blue-500 hover:bg-blue-50 dark:hover:bg-blue-900/20 transition-colors cursor-default"
                              >
                                {field}
                              </code>
                            ))}
                          </div>
                        </div>
                      ))}
                    </div>

                    {/* Common Mistakes Section */}
                    <div className="mt-6 bg-red-50 dark:bg-red-900/20 border border-red-200 dark:border-red-700 p-4 rounded-lg">
                      <h3 className="font-bold text-red-800 dark:text-red-300 mb-3">❌ Common Mistakes - Do NOT Use:</h3>
                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3 text-sm">
                        <div>❌ <code className="bg-red-100 dark:bg-red-900/30 px-2 py-1 rounded">amt</code> → ✓ <code className="bg-green-100 dark:bg-green-900/30 px-2 py-1 rounded text-green-700 dark:text-green-400">amount</code></div>
                        <div>❌ <code className="bg-red-100 dark:bg-red-900/30 px-2 py-1 rounded">shop</code> → ✓ <code className="bg-green-100 dark:bg-green-900/30 px-2 py-1 rounded text-green-700 dark:text-green-400">merchant</code></div>
                        <div>❌ <code className="bg-red-100 dark:bg-red-900/30 px-2 py-1 rounded">account</code> → ✓ <code className="bg-green-100 dark:bg-green-900/30 px-2 py-1 rounded text-green-700 dark:text-green-400">accountId</code></div>
                        <div>❌ <code className="bg-red-100 dark:bg-red-900/30 px-2 py-1 rounded">txnId</code> → ✓ <code className="bg-green-100 dark:bg-green-900/30 px-2 py-1 rounded text-green-700 dark:text-green-400">referenceNumber</code></div>
                        <div>❌ <code className="bg-red-100 dark:bg-red-900/30 px-2 py-1 rounded">bank</code> → ✓ <code className="bg-green-100 dark:bg-green-900/30 px-2 py-1 rounded text-green-700 dark:text-green-400">bankName</code></div>
                        <div>❌ <code className="bg-red-100 dark:bg-red-900/30 px-2 py-1 rounded">bal</code> → ✓ <code className="bg-green-100 dark:bg-green-900/30 px-2 py-1 rounded text-green-700 dark:text-green-400">balance</code></div>
                      </div>
                    </div>
                  </>
                )}
              </div>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  );
};

export default MakerDashboard;
