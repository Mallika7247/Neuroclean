import { LanguageCode } from '../types';

export interface TranslationBundle {
  nav: {
    dashboard: string;
    home: string;
    upload: string;
    history: string;
    notifications: string;
    aiAssistant: string;
    feedback: string;
    help: string;
    profile: string;
    settings: string;
    signOut: string;
  };
  auth: {
    welcomeTitle: string;
    welcomeDesc: string;
    getStarted: string;
    subtitle: string;
    selectPortal: string;
    selectRoleHint: string;
    doctorPortal: string;
    doctorDesc: string;
    patientPortal: string;
    patientDesc: string;
    signIn: string;
    register: string;
    email: string;
    password: string;
    confirmPassword: string;
    fullName: string;
    forgotPassword: string;
    backToLogin: string;
    changePortal: string;
    createAccount: string;
    authenticating: string;
  };
  dashboard: {
    hello: string;
    doctorSubtitle: string;
    patientSubtitle: string;
    uploadNewScan: string;
    totalScans: string;
    mriScans: string;
    xrayScans: string;
    recentScans: string;
    recentDescDoctor: string;
    recentDescPatient: string;
    noScans: string;
    viewResult: string;
  };
  upload: {
    title: string;
    subtitle: string;
    selectScan: string;
    changeScan: string;
    supportedFormats: string;
    chooseFile: string;
    ready: string;
    modality: string;
    bodyRegion: string;
    autoDetect: string;
    submitBtn: string;
    processing: string;
    invalidImageError: string;
  };
  result: {
    back: string;
    diagnosticReport: string;
    disclaimerTitle: string;
    disclaimerBody: string;
    bodyPartLabel: string;
    denoisingStatusLabel: string;
    enhanced: string;
    denoisingFailed: string;
    processingTime: string;
    sliderTab: string;
    sideBySideTab: string;
    denoisedTab: string;
    originalTab: string;
    gradcamTab: string;
    askAssistant: string;
    originalLabel: string;
    denoisedLabel: string;
    gradcamWarning: string;
    probabilitiesTitle: string;
  };
  notifications: {
    title: string;
    subtitle: string;
    unreadCount: string;
    markAllRead: string;
    markRead: string;
    delete: string;
    empty: string;
    viewScan: string;
  };
  settings: {
    title: string;
    subtitle: string;
    accountSettings: string;
    editProfile: string;
    changePassword: string;
    themePreferences: string;
    themeLight: string;
    themeDark: string;
    themeSystem: string;
    languagePreferences: string;
    notificationPreferences: string;
    enableNotifications: string;
    scanAlerts: string;
    reportAlerts: string;
    generalAlerts: string;
    privacySettings: string;
    shareAnalytics: string;
    shareWithDoctor: string;
    encryptCache: string;
    dataManagement: string;
    exportData: string;
    clearHistory: string;
    deleteAccount: string;
    helpSupport: string;
    about: string;
    logout: string;
    saveProfile: string;
    updatePassword: string;
    savedToast: string;
  };
  errors: {
    uploadInvalid: string;
    generic: string;
    passwordMismatch: string;
    passwordShort: string;
  };
}

export const TRANSLATIONS: Record<LanguageCode, TranslationBundle> = {
  en: {
    nav: {
      dashboard: 'Dashboard',
      home: 'Home',
      upload: 'Upload Scan',
      history: 'Scan History',
      notifications: 'Notifications',
      aiAssistant: 'AI Assistant',
      feedback: 'Feedback',
      help: 'Help & Support',
      profile: 'Profile',
      settings: 'Settings',
      signOut: 'Sign Out'
    },
    auth: {
      welcomeTitle: 'Welcome to NeuroClean Clinical Imaging',
      welcomeDesc: 'Real-time AI-assisted MRI denoising, anatomical region detection, brain tumour screening support, and permanent diagnostic reports.',
      getStarted: 'Get Started',
      subtitle: 'AI Medical Image Support Platform',
      selectPortal: 'Select Your Clinical Portal',
      selectRoleHint: 'Choose your access level to continue to sign in.',
      doctorPortal: 'Doctor Portal',
      doctorDesc: 'Review patient scans, denoising outputs, and AI-assisted reports',
      patientPortal: 'Patient Portal',
      patientDesc: 'Upload MRI/X-Ray scans and view AI-assisted screening reports',
      signIn: 'Sign In',
      register: 'Register',
      email: 'Email Address',
      password: 'Password',
      confirmPassword: 'Confirm Password',
      fullName: 'Full Name & Title',
      forgotPassword: 'Forgot Password?',
      backToLogin: 'Back to Login',
      changePortal: 'Change Portal',
      createAccount: 'Register Account',
      authenticating: 'Authenticating...'
    },
    dashboard: {
      hello: 'Hello',
      doctorSubtitle: 'Clinical radiology review & AI-assisted MRI denoising workstation.',
      patientSubtitle: 'Your NeuroClean medical imaging, denoising & screening portal.',
      uploadNewScan: 'Upload New Scan',
      totalScans: 'Total Scans',
      mriScans: 'MRI Scans',
      xrayScans: 'X-Ray Scans',
      recentScans: 'Recent Scans',
      recentDescDoctor: 'Patient & personal diagnostic scans authorized for review',
      recentDescPatient: 'Your latest processed MRI and X-Ray screenings',
      noScans: 'No medical scans uploaded yet. Click "Upload New Scan" to process your first image.',
      viewResult: 'View Result'
    },
    upload: {
      title: 'Upload Medical Scan',
      subtitle: 'Upload an MRI or X-Ray image for validation, autoencoder denoising, Grad-CAM attention, and classification.',
      selectScan: 'Select MRI or X-Ray Scan Image',
      changeScan: 'Change Selected Scan',
      supportedFormats: 'Supports high-resolution PNG, JPEG, WEBP, BMP, or DICOM scans',
      chooseFile: 'Choose File from Computer',
      ready: 'Image Ready for Processing',
      modality: 'Expected Scan Modality',
      bodyRegion: 'Anatomical Region',
      autoDetect: 'Automatic AI Body-Part Detection',
      submitBtn: 'Upload & Analyze Scan',
      processing: 'Running AI denoising & classification...',
      invalidImageError: 'please upload valid image'
    },
    result: {
      back: 'Back',
      diagnosticReport: 'Diagnostic Report',
      disclaimerTitle: 'AI-Assisted Screening Notice:',
      disclaimerBody: 'This output is generated by trained deep learning models for clinical image support only and requires review by a qualified healthcare professional. It is NOT a confirmed medical diagnosis.',
      bodyPartLabel: 'Identified Body Part',
      denoisingStatusLabel: 'Autoencoder Denoising',
      enhanced: 'Enhanced (Autoencoder)',
      denoisingFailed: 'Denoising Unavailable',
      processingTime: 'Processing Time',
      sliderTab: 'Comparison Slider',
      sideBySideTab: 'Side-by-Side',
      denoisedTab: 'Denoised Scan',
      originalTab: 'Original Scan',
      gradcamTab: 'Grad-CAM Heatmap',
      askAssistant: 'Ask AI Assistant',
      originalLabel: 'Original Input Scan',
      denoisedLabel: 'Denoised Scan (Autoencoder)',
      gradcamWarning: 'Grad-CAM highlights regions influencing model attention and is not a confirmed tumour boundary or medical diagnosis.',
      probabilitiesTitle: 'Brain Tumour 4-Class Softmax Probabilities'
    },
    notifications: {
      title: 'Notification Center',
      subtitle: 'Real-time scan processing, report availability, and workstation alerts',
      unreadCount: 'Unread',
      markAllRead: 'Mark All as Read',
      markRead: 'Mark Read',
      delete: 'Delete',
      empty: 'No notifications yet. Notifications appear automatically when scans complete or reports are generated.',
      viewScan: 'View Scan'
    },
    settings: {
      title: 'Settings & Preferences',
      subtitle: 'Manage account security, clinical portal preferences, theme, language, and data controls',
      accountSettings: 'Account Settings',
      editProfile: 'Edit Profile',
      changePassword: 'Change Password',
      themePreferences: 'Theme Preferences',
      themeLight: 'Light Theme',
      themeDark: 'Dark Theme',
      themeSystem: 'System Default',
      languagePreferences: 'Language Preferences',
      notificationPreferences: 'Notification Preferences',
      enableNotifications: 'Enable Notifications',
      scanAlerts: 'Scan Completion Notifications',
      reportAlerts: 'Report Availability Notifications',
      generalAlerts: 'General Application Alerts',
      privacySettings: 'Privacy Settings',
      shareAnalytics: 'Share Anonymized Diagnostic Telemetry',
      shareWithDoctor: 'Allow Authorized Doctor Review of My Scans',
      encryptCache: 'Protect Local Session Storage',
      dataManagement: 'Data Management',
      exportData: 'Export My Clinical Data (JSON)',
      clearHistory: 'Clear Scan History',
      deleteAccount: 'Delete Account Permanently',
      helpSupport: 'Help & Support',
      about: 'About NeuroClean',
      logout: 'Logout',
      saveProfile: 'Save Profile',
      updatePassword: 'Update Password',
      savedToast: 'Preferences saved successfully.'
    },
    errors: {
      uploadInvalid: 'please upload valid image',
      generic: 'An error occurred while processing your request.',
      passwordMismatch: 'New password and confirmation do not match.',
      passwordShort: 'Password must be at least 6 characters long.'
    }
  },
  te: {
    nav: {
      dashboard: 'డ్యాష్‌బోర్డ్',
      home: 'హోమ్',
      upload: 'స్కాన్ అప్‌లోడ్',
      history: 'స్కాన్ చరిత్ర',
      notifications: 'నోటిఫికేషన్లు',
      aiAssistant: 'AI సహాయకుడు',
      feedback: 'అభిప్రాయం',
      help: 'సహాయం',
      profile: 'ప్రొఫైల్',
      settings: 'సెట్టింగ్స్',
      signOut: 'లాగ్ అవుట్'
    },
    auth: {
      welcomeTitle: 'NeuroClean క్లినికల్ ఇమేజింగ్‌కు స్వాగతం',
      welcomeDesc: 'రియల్-టైమ్ AI MRI డీనోయిజింగ్, శరీర భాగ గుర్తింపు మరియు డయాగ్నోస్టిక్ రిపోర్ట్‌లు.',
      getStarted: 'ప్రారంభించండి',
      subtitle: 'AI మెడికల్ ఇమేజ్ సపోర్ట్ ప్లాట్‌ఫారమ్',
      selectPortal: 'మీ క్లినికల్ పోర్టల్‌ను ఎంచుకోండి',
      selectRoleHint: 'సైన్ ఇన్ చేయడానికి మీ యాక్సెస్ స్థాయిని ఎంచుకోండి.',
      doctorPortal: 'డాక్టర్ పోర్టల్',
      doctorDesc: 'రోగి స్కాన్‌లు, డీనోయిజింగ్ మరియు AI నివేదికలను సమీక్షించండి',
      patientPortal: 'పేషెంట్ పోర్టల్',
      patientDesc: 'MRI/X-Ray స్కాన్‌లను అప్‌లోడ్ చేసి నివేదికలను చూడండి',
      signIn: 'సైన్ ఇన్',
      register: 'నమోదు చేసుకోండి',
      email: 'ఇమెయిల్ చిరునామా',
      password: 'పాస్‌వర్డ్',
      confirmPassword: 'పాస్‌వర్డ్ నిర్ధారించండి',
      fullName: 'పూర్తి పేరు',
      forgotPassword: 'పాస్‌వర్డ్ మర్చిపోయారా?',
      backToLogin: 'లాగిన్‌కు తిరిగి వెళ్ళండి',
      changePortal: 'పోర్టల్ మార్చండి',
      createAccount: 'ఖాతా సృష్టించండి',
      authenticating: 'ధృవీకరిస్తోంది...'
    },
    dashboard: {
      hello: 'నమస్కారం',
      doctorSubtitle: 'క్లినికల్ రేడియాలజీ మరియు AI MRI డీనోయిజింగ్ వర్క్‌స్టేషన్.',
      patientSubtitle: 'మీ NeuroClean మెడికల్ ఇమేజింగ్ మరియు స్క్రీనింగ్ పోర్టల్.',
      uploadNewScan: 'కొత్త స్కాన్ అప్‌లోడ్ చేయండి',
      totalScans: 'మొత్తం స్కాన్‌లు',
      mriScans: 'MRI స్కాన్‌లు',
      xrayScans: 'X-Ray స్కాన్‌లు',
      recentScans: 'ఇటీవలి స్కాన్‌లు',
      recentDescDoctor: 'సమీక్ష కోసం అందుబాటులో ఉన్న రోగి మరియు వ్యక్తిగత స్కాన్‌లు',
      recentDescPatient: 'మీ తాజా MRI మరియు X-Ray ఫలితాలు',
      noScans: 'ఇంకా స్కాన్‌లు అప్‌లోడ్ చేయబడలేదు. ప్రారంభించడానికి "కొత్త స్కాన్ అప్‌లోడ్ చేయండి" పై క్లిక్ చేయండి.',
      viewResult: 'ఫలితం చూడండి'
    },
    upload: {
      title: 'మెడికల్ స్కాన్ అప్‌లోడ్ చేయండి',
      subtitle: 'ధృవీకరణ, ఆటోఎన్‌కోడర్ డీనోయిజింగ్ మరియు AI విశ్లేషణ కోసం MRI లేదా X-Ray చిత్రాన్ని అప్‌లోడ్ చేయండి.',
      selectScan: 'MRI లేదా X-Ray స్కాన్ చిత్రాన్ని ఎంచుకోండి',
      changeScan: 'ఎంచుకున్న స్కాన్ మార్చండి',
      supportedFormats: 'PNG, JPEG, WEBP, BMP లేదా DICOM స్కాన్‌లకు మద్దతు ఉంది',
      chooseFile: 'ఫైల్ ఎంచుకోండి',
      ready: 'విశ్లేషణకు చిత్రం సిద్ధంగా ఉంది',
      modality: 'స్కాన్ రకం',
      bodyRegion: 'శరీర భాగం',
      autoDetect: 'స్వయంచాలక AI శరీర భాగ గుర్తింపు',
      submitBtn: 'అప్‌లోడ్ చేసి విశ్లేషించండి',
      processing: 'AI డీనోయిజింగ్ మరియు విశ్లేషణ జరుగుతోంది...',
      invalidImageError: 'please upload valid image'
    },
    result: {
      back: 'వెనుకకు',
      diagnosticReport: 'డయాగ్నోస్టిక్ రిపోర్ట్',
      disclaimerTitle: 'AI-సహాయక స్క్రీనింగ్ గమనిక:',
      disclaimerBody: 'ఈ ఫలితం మెడికల్ ఇమేజ్ సపోర్ట్ కోసం మాత్రమే మరియు అర్హత కలిగిన వైద్య నిపుణుడిచే సమీక్షించబడాలి. ఇది తుది వైద్య నిర్ధారణ కాదు.',
      bodyPartLabel: 'గుర్తించిన శరీర భాగం',
      denoisingStatusLabel: 'ఆటోఎన్‌కోడర్ డీనోయిజింగ్',
      enhanced: 'మెరుగుపరచబడింది (Autoencoder)',
      denoisingFailed: 'డీనోయిజింగ్ అందుబాటులో లేదు',
      processingTime: 'ప్రాసెసింగ్ సమయం',
      sliderTab: 'పోలిక స్లైడర్',
      sideBySideTab: 'పక్కపక్కనే',
      denoisedTab: 'డీనోయిజ్డ్ స్కాన్',
      originalTab: 'అసలు స్కాన్',
      gradcamTab: 'Grad-CAM హీట్‌మ్యాప్',
      askAssistant: 'AI సహాయకుడిని అడగండి',
      originalLabel: 'అసలు స్కాన్ చిత్రం',
      denoisedLabel: 'డీనోయిజ్డ్ స్కాన్ (Autoencoder)',
      gradcamWarning: 'Grad-CAM మోడల్ దృష్టిని మాత్రమే చూపుతుంది; ఇది ఖచ్చితమైన ట్యూమర్ సరిహద్దు లేదా వైద్య నిర్ధారణ కాదు.',
      probabilitiesTitle: 'Brain Tumour 4-Class Softmax Probabilities'
    },
    notifications: {
      title: 'నోటిఫికేషన్ కేంద్రం',
      subtitle: 'స్కాన్ పూర్తి మరియు రిపోర్ట్ అలర్ట్‌లు',
      unreadCount: 'చదవనివి',
      markAllRead: 'అన్నీ చదివినట్లు గుర్తించు',
      markRead: 'చదివినట్లు గుర్తించు',
      delete: 'తొలగించు',
      empty: 'ఇంకా నోటిఫికేషన్లు లేవు.',
      viewScan: 'స్కాన్ చూడండి'
    },
    settings: {
      title: 'సెట్టింగ్స్ మరియు ప్రాధాన్యతలు',
      subtitle: 'ఖాతా భద్రత, థీమ్, భాష, నోటిఫికేషన్లు మరియు డేటా నియంత్రణలను నిర్వహించండి',
      accountSettings: 'ఖాతా సెట్టింగ్స్',
      editProfile: 'ప్రొఫైల్ సవరించండి',
      changePassword: 'పాస్‌వర్డ్ మార్చండి',
      themePreferences: 'థీమ్ ప్రాధాన్యతలు',
      themeLight: 'లైట్ థీమ్',
      themeDark: 'డార్క్ థీమ్',
      themeSystem: 'సిస్టమ్ డిఫాల్ట్',
      languagePreferences: 'భాష ప్రాధాన్యతలు',
      notificationPreferences: 'నోటిఫికేషన్ ప్రాధాన్యతలు',
      enableNotifications: 'నోటిఫికేషన్లను ప్రారంభించు',
      scanAlerts: 'స్కాన్ పూర్తి అలర్ట్‌లు',
      reportAlerts: 'రిపోర్ట్ అందుబాటు అలర్ట్‌లు',
      generalAlerts: 'సాధారణ యాప్ అలర్ట్‌లు',
      privacySettings: 'గోప్యతా సెట్టింగ్స్',
      shareAnalytics: 'అనామక విశ్లేషణ డేటాను పంచుకోండి',
      shareWithDoctor: 'డాక్టర్ నా స్కాన్‌లను సమీక్షించడానికి అనుమతించు',
      encryptCache: 'స్థానిక సెషన్ నిల్వను రక్షించండి',
      dataManagement: 'డేటా నిర్వహణ',
      exportData: 'నా డేటాను ఎగుమతి చేయండి (JSON)',
      clearHistory: 'స్కాన్ చరిత్రను క్లియర్ చేయండి',
      deleteAccount: 'ఖాతాను శాశ్వతంగా తొలగించండి',
      helpSupport: 'సహాయం & మద్దతు',
      about: 'NeuroClean గురించి',
      logout: 'లాగ్ అవుట్',
      saveProfile: 'ప్రొఫైల్ సేవ్ చేయండి',
      updatePassword: 'పాస్‌వర్డ్ అప్‌డేట్ చేయండి',
      savedToast: 'ప్రాధాన్యతలు సేవ్ చేయబడ్డాయి.'
    },
    errors: {
      uploadInvalid: 'please upload valid image',
      generic: 'మీ అభ్యర్థనను ప్రాసెస్ చేయడంలో లోపం ఏర్పడింది.',
      passwordMismatch: 'కొత్త పాస్‌వర్డ్ మరియు నిర్ధారణ సరిపోలలేదు.',
      passwordShort: 'పాస్‌వర్డ్ కనీసం 6 అక్షరాలు ఉండాలి.'
    }
  },
  hi: {
    nav: {
      dashboard: 'डैशबोर्ड',
      home: 'होम',
      upload: 'स्कैन अपलोड करें',
      history: 'स्कैन इतिहास',
      notifications: 'सूचनाएं',
      aiAssistant: 'AI सहायक',
      feedback: 'प्रतिक्रिया',
      help: 'सहायता',
      profile: 'प्रोफ़ाइल',
      settings: 'सेटिंग्स',
      signOut: 'लॉग आउट'
    },
    auth: {
      welcomeTitle: 'NeuroClean क्लिनिकल इमेजिंग में आपका स्वागत है',
      welcomeDesc: 'रियल-टाइम AI MRI डीनोइज़िंग, शरीर भाग पहचान, और स्थायी डायग्नोस्टिक रिपोर्ट।',
      getStarted: 'शुरू करें',
      subtitle: 'AI मेडिकल इमेज सपोर्ट प्लेटफ़ॉर्म',
      selectPortal: 'अपना क्लिनिकल पोर्टल चुनें',
      selectRoleHint: 'साइन इन करने के लिए अपना एक्सेस स्तर चुनें।',
      doctorPortal: 'डॉक्टर पोर्टल',
      doctorDesc: 'मरीजों के स्कैन, डीनोइज़िंग और AI रिपोर्ट की समीक्षा करें',
      patientPortal: 'रोगी पोर्टल',
      patientDesc: 'MRI/X-Ray स्कैन अपलोड करें और स्क्रीनिंग रिपोर्ट देखें',
      signIn: 'साइन इन',
      register: 'रजिस्टर करें',
      email: 'ईमेल पता',
      password: 'पासवर्ड',
      confirmPassword: 'पासवर्ड की पुष्टि करें',
      fullName: 'पूरा नाम',
      forgotPassword: 'पासवर्ड भूल गए?',
      backToLogin: 'लॉगिन पर वापस जाएं',
      changePortal: 'पोर्टल बदलें',
      createAccount: 'खाता बनाएं',
      authenticating: 'सत्यापन हो रहा है...'
    },
    dashboard: {
      hello: 'नमस्ते',
      doctorSubtitle: 'क्लिनिकल रेडियोलॉजी और AI MRI डीनोइज़िंग वर्कस्टेशन।',
      patientSubtitle: 'आपका NeuroClean मेडिकल इमेजिंग और स्क्रीनिंग पोर्टल।',
      uploadNewScan: 'नया स्कैन अपलोड करें',
      totalScans: 'कुल स्कैन',
      mriScans: 'MRI स्कैन',
      xrayScans: 'X-Ray स्कैन',
      recentScans: 'हाल के स्कैन',
      recentDescDoctor: 'समीक्षा के लिए उपलब्ध रोगी और व्यक्तिगत स्कैन',
      recentDescPatient: 'आपके नवीनतम MRI और X-Ray परिणाम',
      noScans: 'अभी तक कोई स्कैन अपलोड नहीं किया गया है। शुरू करने के लिए "नया स्कैन अपलोड करें" पर क्लिक करें।',
      viewResult: 'परिणाम देखें'
    },
    upload: {
      title: 'मेडिकल स्कैन अपलोड करें',
      subtitle: 'सत्यापन, ऑटोएनकोडर डीनोइज़िंग, Grad-CAM और वर्गीकरण के लिए MRI या X-Ray अपलोड करें।',
      selectScan: 'MRI या X-Ray स्कैन छवि चुनें',
      changeScan: 'चयनित स्कैन बदलें',
      supportedFormats: 'PNG, JPEG, WEBP, BMP या DICOM स्कैन समर्थित हैं',
      chooseFile: 'कंप्यूटर से फ़ाइल चुनें',
      ready: 'प्रोसेसिंग के लिए छवि तैयार है',
      modality: 'अपेक्षित स्कैन प्रकार',
      bodyRegion: 'शरीर का भाग',
      autoDetect: 'स्वचालित AI शरीर-भाग पहचान',
      submitBtn: 'अपलोड और विश्लेषण करें',
      processing: 'AI डीनोइज़िंग और विश्लेषण चल रहा है...',
      invalidImageError: 'please upload valid image'
    },
    result: {
      back: 'वापस',
      diagnosticReport: 'डायग्नोस्टिक रिपोर्ट',
      disclaimerTitle: 'AI-सहायता प्राप्त स्क्रीनिंग सूचना:',
      disclaimerBody: 'यह परिणाम केवल मेडिकल इमेज सहायता के लिए है और इसकी समीक्षा योग्य चिकित्सक द्वारा की जानी चाहिए। यह पुष्ट नैदानिक निदान नहीं है।',
      bodyPartLabel: 'पहचाना गया शरीर भाग',
      denoisingStatusLabel: 'ऑटोएनकोडर डीनोइज़िंग',
      enhanced: 'बेहतर (Autoencoder)',
      denoisingFailed: 'डीनोइज़िंग अनुपलब्ध',
      processingTime: 'प्रोसेसिंग समय',
      sliderTab: 'तुलना स्लाइडर',
      sideBySideTab: 'साथ-साथ',
      denoisedTab: 'डीनोइज़्ड स्कैन',
      originalTab: 'मूल स्कैन',
      gradcamTab: 'Grad-CAM हीटमैप',
      askAssistant: 'AI सहायक से पूछें',
      originalLabel: 'मूल इनपुट स्कैन',
      denoisedLabel: 'डीनोइज़्ड स्कैन (Autoencoder)',
      gradcamWarning: 'Grad-CAM केवल मॉडल के ध्यान क्षेत्र को दर्शाता है; यह सटीक ट्यूमर सीमा या चिकित्सकीय निदान नहीं है।',
      probabilitiesTitle: 'Brain Tumour 4-Class Softmax Probabilities'
    },
    notifications: {
      title: 'सूचना केंद्र',
      subtitle: 'स्कैन पूर्ण होने और रिपोर्ट उपलब्धता के वास्तविक समय अलर्ट',
      unreadCount: 'अपठित',
      markAllRead: 'सभी को पठित चिह्नित करें',
      markRead: 'पठित चिह्नित करें',
      delete: 'हटाएं',
      empty: 'अभी कोई सूचना नहीं है। स्कैन पूरा होने पर अलर्ट अपने आप दिखाई देंगे।',
      viewScan: 'स्कैन देखें'
    },
    settings: {
      title: 'सेटिंग्स और प्राथमिकताएं',
      subtitle: 'खाता सुरक्षा, थीम, भाषा, सूचनाएं और डेटा प्रबंधन नियंत्रित करें',
      accountSettings: 'खाता सेटिंग्स',
      editProfile: 'प्रोफ़ाइल संपादित करें',
      changePassword: 'पासवर्ड बदलें',
      themePreferences: 'थीम प्राथमिकताएं',
      themeLight: 'लाइट थीम',
      themeDark: 'डार्क थीम',
      themeSystem: 'सिस्टम डिफ़ॉल्ट',
      languagePreferences: 'भाषा प्राथमिकताएं',
      notificationPreferences: 'सूचना प्राथमिकताएं',
      enableNotifications: 'सूचनाएं सक्षम करें',
      scanAlerts: 'स्कैन पूर्ण होने की सूचना',
      reportAlerts: 'रिपोर्ट उपलब्धता सूचना',
      generalAlerts: 'सामान्य एप्लिकेशन अलर्ट',
      privacySettings: 'गोपनीयता सेटिंग्स',
      shareAnalytics: 'अनाम डायग्नोस्टिक टेलीमेट्री साझा करें',
      shareWithDoctor: 'डॉक्टर को मेरे स्कैन की समीक्षा की अनुमति दें',
      encryptCache: 'स्थानीय सत्र संग्रहण सुरक्षित रखें',
      dataManagement: 'डेटा प्रबंधन',
      exportData: 'मेरा डेटा निर्यात करें (JSON)',
      clearHistory: 'स्कैन इतिहास साफ़ करें',
      deleteAccount: 'खाता स्थायी रूप से हटाएं',
      helpSupport: 'सहायता और समर्थन',
      about: 'NeuroClean के बारे में',
      logout: 'लॉग आउट',
      saveProfile: 'प्रोफ़ाइल सहेजें',
      updatePassword: 'पासवर्ड अपडेट करें',
      savedToast: 'प्राथमिकताएं सफलतापूर्वक सहेजी गईं।'
    },
    errors: {
      uploadInvalid: 'please upload valid image',
      generic: 'आपका अनुरोध संसाधित करते समय एक त्रुटि हुई।',
      passwordMismatch: 'नया पासवर्ड और पुष्टि मेल नहीं खाते।',
      passwordShort: 'पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।'
    }
  }
};
