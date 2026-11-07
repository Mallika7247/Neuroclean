import React, { useState, useEffect } from 'react';
import {
  StyleSheet,
  Text,
  View,
  TouchableOpacity,
  TextInput,
  ScrollView,
  Image,
  SafeAreaView,
  StatusBar,
  ActivityIndicator,
  Alert
} from 'react-native';

// Types
type NavTab = 'home' | 'history' | 'ai-assistant' | 'profile';
type AuthScreen = 'splash' | 'login' | 'register' | 'forgot' | 'main';

interface ScanItem {
  id: string;
  scanType: 'MRI' | 'X-Ray';
  bodyPart: string;
  tumourStatus: 'Tumour Detected' | 'No Tumour Detected';
  confidence: number;
  date: string;
  originalImageUrl: string;
  denoisedImageUrl: string;
  hasTumourHighlight: boolean;
}

export default function App() {
  // Navigation & Auth State
  const [screen, setScreen] = useState<AuthScreen>('splash');
  const [currentTab, setCurrentTab] = useState<NavTab>('home');
  const [activeScan, setActiveScan] = useState<ScanItem | null>(null);
  const [isUploading, setIsUploading] = useState(false);

  // User State
  const [userName, setUserName] = useState('Dr. Sarah Jenkins');
  const [email, setEmail] = useState('sarah.jenkins@hospital.org');
  const [password, setPassword] = useState('password123');

  // AI Assistant State
  const [chatInput, setChatInput] = useState('');
  const [chatMessages, setChatMessages] = useState([
    {
      id: '1',
      sender: 'assistant',
      text: 'Hello! I am your NeuroClean AI Medical Knowledge Assistant. Ask me anything about MRI, X-Ray, or denoising filters.'
    }
  ]);

  // Initial Mock Scans Data
  const [scans, setScans] = useState<ScanItem[]>([
    {
      id: 'scn_101',
      scanType: 'MRI',
      bodyPart: 'Brain',
      tumourStatus: 'Tumour Detected',
      confidence: 96.4,
      date: '2026-09-28',
      originalImageUrl: 'https://images.unsplash.com/photo-1559757175-5700dde675bc?auto=format&fit=crop&w=800&q=80',
      denoisedImageUrl: 'https://images.unsplash.com/photo-1559757175-5700dde675bc?auto=format&fit=crop&w=800&q=80',
      hasTumourHighlight: true
    },
    {
      id: 'scn_102',
      scanType: 'X-Ray',
      bodyPart: 'Chest',
      tumourStatus: 'No Tumour Detected',
      confidence: 98.1,
      date: '2026-09-29',
      originalImageUrl: 'https://images.unsplash.com/photo-1516549655169-df83a0774514?auto=format&fit=crop&w=800&q=80',
      denoisedImageUrl: 'https://images.unsplash.com/photo-1516549655169-df83a0774514?auto=format&fit=crop&w=800&q=80',
      hasTumourHighlight: false
    }
  ]);

  // 1. 3-Second Splash Timer
  useEffect(() => {
    const timer = setTimeout(() => {
      setScreen('login');
    }, 3000);
    return () => clearTimeout(timer);
  }, []);

  const mriCount = scans.filter(s => s.scanType === 'MRI').length;
  const xrayCount = scans.filter(s => s.scanType === 'X-Ray').length;

  // Handle New Scan Upload Simulation
  const handleUploadScan = (type: 'MRI' | 'X-Ray', part: string) => {
    setIsUploading(true);
    setTimeout(() => {
      const isBrain = part === 'Brain';
      const newScan: ScanItem = {
        id: `scn_${Date.now()}`,
        scanType: type,
        bodyPart: part,
        tumourStatus: isBrain ? 'Tumour Detected' : 'No Tumour Detected',
        confidence: isBrain ? 95.8 : 98.4,
        date: new Date().toISOString().split('T')[0],
        originalImageUrl: 'https://images.unsplash.com/photo-1559757175-5700dde675bc?auto=format&fit=crop&w=800&q=80',
        denoisedImageUrl: 'https://images.unsplash.com/photo-1559757175-5700dde675bc?auto=format&fit=crop&w=800&q=80',
        hasTumourHighlight: isBrain
      };
      setScans([newScan, ...scans]);
      setActiveScan(newScan);
      setIsUploading(false);
    }, 1500);
  };

  const handleAskAI = (questionText?: string) => {
    const q = questionText || chatInput;
    if (!q.trim()) return;

    const userMsg = { id: Date.now().toString(), sender: 'user', text: q };
    let reply = "NeuroClean provides AI-enhanced medical image support, denoising filter evaluation, and localized anomaly highlights.";
    const lower = q.toLowerCase();
    if (lower.includes('mri')) {
      reply = "MRI uses strong magnetic fields and radio waves to generate detailed anatomical cross-sections of soft tissues.";
    } else if (lower.includes('x-ray') || lower.includes('xray')) {
      reply = "X-Rays visualize bony structures and lung tissue densities using targeted electromagnetic radiation.";
    } else if (lower.includes('denois')) {
      reply = "Denoising algorithms remove radiofrequency grain and sensor noise while preserving critical diagnostic tissue margins.";
    }

    const aiMsg = { id: (Date.now() + 1).toString(), sender: 'assistant', text: reply };
    setChatMessages([...chatMessages, userMsg, aiMsg]);
    setChatInput('');
  };

  // --- 1. SPLASH SCREEN UI ---
  if (screen === 'splash') {
    return (
      <SafeAreaView style={styles.splashContainer}>
        <StatusBar barStyle="dark-content" backgroundColor="#FFFFFF" />
        <View style={styles.splashContent}>
          {/* Medical Cross Logo */}
          <View style={styles.logoBadge}>
            <Text style={styles.logoCross}>┼</Text>
          </View>
          <Text style={styles.splashTitle}>NEUROCLEAN</Text>
          <Text style={styles.splashSubtitle}>AI Medical Image Support</Text>
          <ActivityIndicator color="#0284C7" style={{ marginTop: 40 }} />
        </View>
      </SafeAreaView>
    );
  }

  // --- 2. AUTHENTICATION UI (LOGIN / REGISTER / FORGOT) ---
  if (screen === 'login' || screen === 'register' || screen === 'forgot') {
    return (
      <SafeAreaView style={styles.authContainer}>
        <StatusBar barStyle="dark-content" backgroundColor="#FFFFFF" />
        <ScrollView contentContainerStyle={{ padding: 24, flexGrow: 1, justifyContent: 'center' }}>
          <View style={{ alignItems: 'center', marginBottom: 32 }}>
            <View style={styles.logoBadge}>
              <Text style={styles.logoCross}>┼</Text>
            </View>
            <Text style={styles.splashTitle}>NEUROCLEAN</Text>
            <Text style={styles.splashSubtitle}>Clinical Workstation Login</Text>
          </View>

          {screen === 'login' && (
            <View style={styles.card}>
              <Text style={styles.cardHeaderTitle}>Welcome Back</Text>
              <Text style={styles.cardHeaderSub}>Sign in to access medical imaging support.</Text>

              <Text style={styles.label}>Email Address</Text>
              <TextInput
                style={styles.input}
                value={email}
                onChangeText={setEmail}
                placeholder="doctor@hospital.org"
                autoCapitalize="none"
              />

              <Text style={styles.label}>Password</Text>
              <TextInput
                style={styles.input}
                value={password}
                onChangeText={setPassword}
                secureTextEntry
                placeholder="••••••••"
              />

              <TouchableOpacity style={styles.btnPrimary} onPress={() => setScreen('main')}>
                <Text style={styles.btnPrimaryText}>Sign In</Text>
              </TouchableOpacity>

              <TouchableOpacity onPress={() => setScreen('forgot')} style={{ marginTop: 16, alignItems: 'center' }}>
                <Text style={{ color: '#0284C7', fontSize: 14 }}>Forgot Password?</Text>
              </TouchableOpacity>

              <TouchableOpacity onPress={() => setScreen('register')} style={{ marginTop: 12, alignItems: 'center' }}>
                <Text style={{ color: '#64748B', fontSize: 14 }}>
                  Don't have an account? <Text style={{ color: '#0284C7', fontWeight: '600' }}>Register</Text>
                </Text>
              </TouchableOpacity>
            </View>
          )}

          {screen === 'register' && (
            <View style={styles.card}>
              <Text style={styles.cardHeaderTitle}>Create Account</Text>
              <Text style={styles.cardHeaderSub}>Register as a clinical radiologist.</Text>

              <Text style={styles.label}>Full Name</Text>
              <TextInput style={styles.input} value={userName} onChangeText={setUserName} />

              <Text style={styles.label}>Email Address</Text>
              <TextInput style={styles.input} value={email} onChangeText={setEmail} />

              <Text style={styles.label}>Password</Text>
              <TextInput style={styles.input} value={password} onChangeText={setPassword} secureTextEntry />

              <TouchableOpacity style={styles.btnPrimary} onPress={() => setScreen('main')}>
                <Text style={styles.btnPrimaryText}>Register Account</Text>
              </TouchableOpacity>

              <TouchableOpacity onPress={() => setScreen('login')} style={{ marginTop: 16, alignItems: 'center' }}>
                <Text style={{ color: '#64748B', fontSize: 14 }}>
                  Already registered? <Text style={{ color: '#0284C7', fontWeight: '600' }}>Sign In</Text>
                </Text>
              </TouchableOpacity>
            </View>
          )}

          {screen === 'forgot' && (
            <View style={styles.card}>
              <Text style={styles.cardHeaderTitle}>Reset Password</Text>
              <Text style={styles.cardHeaderSub}>Enter your registered email.</Text>

              <Text style={styles.label}>Email Address</Text>
              <TextInput style={styles.input} value={email} onChangeText={setEmail} />

              <TouchableOpacity style={styles.btnPrimary} onPress={() => { Alert.alert('Sent', 'Reset link dispatched'); setScreen('login'); }}>
                <Text style={styles.btnPrimaryText}>Send Instructions</Text>
              </TouchableOpacity>

              <TouchableOpacity onPress={() => setScreen('login')} style={{ marginTop: 16, alignItems: 'center' }}>
                <Text style={{ color: '#0284C7', fontSize: 14 }}>← Back to Sign In</Text>
              </TouchableOpacity>
            </View>
          )}
        </ScrollView>
      </SafeAreaView>
    );
  }

  // --- 3. MAIN APPLICATION (WITH BOTTOM NAVIGATION) ---
  return (
    <SafeAreaView style={styles.mainContainer}>
      <StatusBar barStyle="dark-content" backgroundColor="#FFFFFF" />

      {/* TOP HEADER */}
      <View style={styles.headerBar}>
        <View style={{ flexDirection: 'row', alignItems: 'center' }}>
          <Text style={styles.headerLogoCross}>┼</Text>
          <Text style={styles.headerTitle}>NEUROCLEAN</Text>
        </View>
        <TouchableOpacity onPress={() => { setActiveScan(null); setCurrentTab('profile'); }} style={styles.profileBadge}>
          <Text style={styles.profileBadgeText}>{userName.charAt(0)}</Text>
        </TouchableOpacity>
      </View>

      {/* ACTIVE SCAN RESULT DETAIL VIEW OVERLAY */}
      {activeScan ? (
        <ScrollView style={{ flex: 1, padding: 16 }}>
          <TouchableOpacity onPress={() => setActiveScan(null)} style={styles.btnOutline}>
            <Text style={styles.btnOutlineText}>← Back to Dashboard</Text>
          </TouchableOpacity>

          <Text style={[styles.cardHeaderTitle, { marginTop: 16 }]}>Scan Diagnostic Result</Text>
          <Text style={styles.cardHeaderSub}>ID: {activeScan.id} • {activeScan.date}</Text>

          <View style={[styles.card, { marginTop: 16 }]}>
            <View style={{ flexDirection: 'row', justifyContent: 'space-between', marginBottom: 12 }}>
              <Text style={{ fontWeight: '700', fontSize: 16, color: '#0F172A' }}>{activeScan.bodyPart} ({activeScan.scanType})</Text>
              <Text style={{ fontWeight: '700', color: activeScan.tumourStatus === 'Tumour Detected' ? '#DC2626' : '#16A34A' }}>
                {activeScan.tumourStatus}
              </Text>
            </View>
            <Text style={{ color: '#0284C7', fontWeight: '600', marginBottom: 16 }}>Model Confidence: {activeScan.confidence}%</Text>

            <Text style={{ fontSize: 12, color: '#64748B', marginBottom: 4 }}>Denoised & AI Analyzed Image</Text>
            <View style={{ height: 220, backgroundColor: '#000', borderRadius: 8, overflow: 'hidden' }}>
              <Image source={{ uri: activeScan.denoisedImageUrl }} style={{ width: '100%', height: '100%' }} resizeMode="contain" />
            </View>

            <TouchableOpacity style={[styles.btnPrimary, { marginTop: 16 }]} onPress={() => Alert.alert('Report', 'Clinical Report exported to downloads.')}>
              <Text style={styles.btnPrimaryText}>Download Diagnostic Report</Text>
            </TouchableOpacity>
          </View>
        </ScrollView>
      ) : (
        <View style={{ flex: 1 }}>
          {/* TAB 1: HOME DASHBOARD */}
          {currentTab === 'home' && (
            <ScrollView style={{ flex: 1, padding: 16 }}>
              <Text style={styles.greetingTitle}>Hello, {userName}</Text>
              <Text style={styles.greetingSub}>AI Medical Image Support Dashboard</Text>

              {/* STATS CARDS */}
              <View style={styles.statsRow}>
                <View style={styles.statCard}>
                  <Text style={styles.statNum}>{scans.length}</Text>
                  <Text style={styles.statLabel}>Total Scans</Text>
                </View>

                <View style={styles.statCard}>
                  <Text style={[styles.statNum, { color: '#0284C7' }]}>{mriCount}</Text>
                  <Text style={styles.statLabel}>MRI Scans</Text>
                </View>

                <View style={styles.statCard}>
                  <Text style={[styles.statNum, { color: '#16A34A' }]}>{xrayCount}</Text>
                  <Text style={styles.statLabel}>X-Ray Scans</Text>
                </View>
              </View>

              {/* UPLOAD ACTION BUTTON */}
              <TouchableOpacity
                style={[styles.btnPrimary, { marginVertical: 20, paddingVertical: 14 }]}
                onPress={() => handleUploadScan('MRI', 'Brain')}
                disabled={isUploading}
              >
                {isUploading ? (
                  <ActivityIndicator color="#FFF" />
                ) : (
                  <Text style={styles.btnPrimaryText}>+ Upload New Scan</Text>
                )}
              </TouchableOpacity>

              {/* RECENT SCANS */}
              <Text style={styles.sectionHeader}>Recent Scans</Text>
              {scans.map(item => (
                <TouchableOpacity key={item.id} style={styles.scanCard} onPress={() => setActiveScan(item)}>
                  <View style={{ flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' }}>
                    <View>
                      <Text style={{ fontWeight: '700', fontSize: 16, color: '#0F172A' }}>{item.bodyPart} Region</Text>
                      <Text style={{ fontSize: 12, color: '#64748B' }}>{item.scanType} • {item.date}</Text>
                    </View>
                    <Text style={{ fontWeight: '600', color: item.tumourStatus === 'Tumour Detected' ? '#DC2626' : '#16A34A' }}>
                      {item.tumourStatus}
                    </Text>
                  </View>
                </TouchableOpacity>
              ))}
            </ScrollView>
          )}

          {/* TAB 2: SCAN HISTORY */}
          {currentTab === 'history' && (
            <ScrollView style={{ flex: 1, padding: 16 }}>
              <Text style={styles.sectionHeader}>Scan History Archive</Text>
              {scans.map(item => (
                <TouchableOpacity key={item.id} style={styles.scanCard} onPress={() => setActiveScan(item)}>
                  <Text style={{ fontWeight: '700', fontSize: 16, color: '#0F172A' }}>{item.bodyPart} ({item.scanType})</Text>
                  <Text style={{ fontSize: 12, color: '#64748B', marginTop: 4 }}>Recorded: {item.date}</Text>
                  <Text style={{ fontWeight: '600', color: item.tumourStatus === 'Tumour Detected' ? '#DC2626' : '#16A34A', marginTop: 6 }}>
                    {item.tumourStatus} ({item.confidence}%)
                  </Text>
                </TouchableOpacity>
              ))}
            </ScrollView>
          )}

          {/* TAB 3: AI ASSISTANT */}
          {currentTab === 'ai-assistant' && (
            <View style={{ flex: 1, padding: 16 }}>
              <Text style={styles.sectionHeader}>AI Assistant</Text>
              <Text style={styles.disclaimerBanner}>
                Disclaimer: AI Assistant provides educational info only and does not replace professional medical diagnosis.
              </Text>

              <ScrollView style={{ flex: 1, marginVertical: 12 }}>
                {chatMessages.map(msg => (
                  <View key={msg.id} style={[styles.chatBubble, msg.sender === 'user' ? styles.userBubble : styles.aiBubble]}>
                    <Text style={{ color: msg.sender === 'user' ? '#0284C7' : '#0F172A', fontSize: 14 }}>{msg.text}</Text>
                  </View>
                ))}
              </ScrollView>

              <View style={{ flexDirection: 'row', gap: 8 }}>
                <TextInput
                  style={[styles.input, { flex: 1, marginBottom: 0 }]}
                  placeholder="Ask a question about MRI or X-Rays..."
                  value={chatInput}
                  onChangeText={setChatInput}
                />
                <TouchableOpacity style={styles.btnPrimary} onPress={() => handleAskAI()}>
                  <Text style={styles.btnPrimaryText}>Ask</Text>
                </TouchableOpacity>
              </View>
            </View>
          )}

          {/* TAB 4: PROFILE */}
          {currentTab === 'profile' && (
            <ScrollView style={{ flex: 1, padding: 16 }}>
              <Text style={styles.sectionHeader}>User Profile</Text>

              <View style={[styles.card, { alignItems: 'center', marginVertical: 16 }]}>
                <View style={styles.avatarLarge}>
                  <Text style={styles.avatarLargeText}>{userName.charAt(0)}</Text>
                </View>
                <Text style={{ fontWeight: '700', fontSize: 18, color: '#0F172A', marginTop: 8 }}>{userName}</Text>
                <Text style={{ color: '#64748B', fontSize: 14 }}>{email}</Text>
              </View>

              <View style={styles.card}>
                <Text style={styles.label}>Utilization Stats</Text>
                <Text style={{ fontSize: 14, color: '#0F172A' }}>• Total Scans Processed: {scans.length}</Text>
                <Text style={{ fontSize: 14, color: '#0F172A', marginTop: 4 }}>• MRI Scans: {mriCount}</Text>
                <Text style={{ fontSize: 14, color: '#0F172A', marginTop: 4 }}>• X-Ray Scans: {xrayCount}</Text>

                <TouchableOpacity style={[styles.btnOutline, { marginTop: 24 }]} onPress={() => setScreen('login')}>
                  <Text style={{ color: '#DC2626', fontWeight: '600' }}>Logout</Text>
                </TouchableOpacity>
              </View>
            </ScrollView>
          )}
        </View>
      )}

      {/* BOTTOM NAVIGATION BAR */}
      <View style={styles.bottomNav}>
        <TouchableOpacity style={styles.navItem} onPress={() => { setActiveScan(null); setCurrentTab('home'); }}>
          <Text style={[styles.navText, currentTab === 'home' && styles.navTextActive]}>Home</Text>
        </TouchableOpacity>

        <TouchableOpacity style={styles.navItem} onPress={() => { setActiveScan(null); setCurrentTab('history'); }}>
          <Text style={[styles.navText, currentTab === 'history' && styles.navTextActive]}>History</Text>
        </TouchableOpacity>

        <TouchableOpacity style={styles.navItem} onPress={() => { setActiveScan(null); setCurrentTab('ai-assistant'); }}>
          <Text style={[styles.navText, currentTab === 'ai-assistant' && styles.navTextActive]}>AI Assistant</Text>
        </TouchableOpacity>

        <TouchableOpacity style={styles.navItem} onPress={() => { setActiveScan(null); setCurrentTab('profile'); }}>
          <Text style={[styles.navText, currentTab === 'profile' && styles.navTextActive]}>Profile</Text>
        </TouchableOpacity>
      </View>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  splashContainer: {
    flex: 1,
    backgroundColor: '#FFFFFF',
    justifyContent: 'center',
    alignItems: 'center'
  },
  splashContent: {
    alignItems: 'center'
  },
  logoBadge: {
    width: 64,
    height: 64,
    borderRadius: 16,
    backgroundColor: '#E0F2FE',
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: 16
  },
  logoCross: {
    fontSize: 32,
    color: '#0284C7',
    fontWeight: 'bold'
  },
  splashTitle: {
    fontSize: 24,
    fontWeight: 'bold',
    color: '#0F172A',
    letterSpacing: 2
  },
  splashSubtitle: {
    fontSize: 14,
    color: '#64748B',
    marginTop: 6
  },
  authContainer: {
    flex: 1,
    backgroundColor: '#F8FAFC'
  },
  mainContainer: {
    flex: 1,
    backgroundColor: '#F8FAFC'
  },
  headerBar: {
    height: 60,
    backgroundColor: '#FFFFFF',
    borderBottomWidth: 1,
    borderBottomColor: '#E2E8F0',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16
  },
  headerLogoCross: {
    fontSize: 22,
    color: '#0284C7',
    marginRight: 8
  },
  headerTitle: {
    fontSize: 18,
    fontWeight: 'bold',
    color: '#0284C7'
  },
  profileBadge: {
    width: 36,
    height: 36,
    borderRadius: 18,
    backgroundColor: '#0284C7',
    justifyContent: 'center',
    alignItems: 'center'
  },
  profileBadgeText: {
    color: '#FFFFFF',
    fontWeight: 'bold',
    fontSize: 16
  },
  card: {
    backgroundColor: '#FFFFFF',
    borderRadius: 12,
    padding: 20,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    elevation: 2
  },
  cardHeaderTitle: {
    fontSize: 20,
    fontWeight: 'bold',
    color: '#0F172A'
  },
  cardHeaderSub: {
    fontSize: 14,
    color: '#64748B',
    marginTop: 4,
    marginBottom: 16
  },
  label: {
    fontSize: 13,
    fontWeight: '600',
    color: '#334155',
    marginBottom: 6
  },
  input: {
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 8,
    paddingHorizontal: 12,
    paddingVertical: 10,
    fontSize: 14,
    marginBottom: 16,
    color: '#0F172A'
  },
  btnPrimary: {
    backgroundColor: '#0284C7',
    borderRadius: 8,
    paddingVertical: 12,
    paddingHorizontal: 20,
    alignItems: 'center',
    justifyContent: 'center'
  },
  btnPrimaryText: {
    color: '#FFFFFF',
    fontWeight: '600',
    fontSize: 15
  },
  btnOutline: {
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 8,
    paddingVertical: 10,
    paddingHorizontal: 16,
    alignItems: 'center'
  },
  btnOutlineText: {
    color: '#334155',
    fontWeight: '500'
  },
  greetingTitle: {
    fontSize: 22,
    fontWeight: 'bold',
    color: '#0F172A'
  },
  greetingSub: {
    fontSize: 14,
    color: '#64748B',
    marginTop: 2
  },
  statsRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginTop: 16
  },
  statCard: {
    flex: 1,
    backgroundColor: '#FFFFFF',
    borderRadius: 8,
    padding: 12,
    marginHorizontal: 4,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    alignItems: 'center'
  },
  statNum: {
    fontSize: 20,
    fontWeight: 'bold',
    color: '#0F172A'
  },
  statLabel: {
    fontSize: 11,
    color: '#64748B',
    marginTop: 2
  },
  sectionHeader: {
    fontSize: 18,
    fontWeight: 'bold',
    color: '#0F172A',
    marginBottom: 12
  },
  scanCard: {
    backgroundColor: '#FFFFFF',
    borderRadius: 8,
    padding: 14,
    borderWidth: 1,
    borderColor: '#E2E8F0',
    marginBottom: 10
  },
  bottomNav: {
    height: 60,
    backgroundColor: '#FFFFFF',
    borderTopWidth: 1,
    borderTopColor: '#E2E8F0',
    flexDirection: 'row',
    justifyContent: 'space-around',
    alignItems: 'center'
  },
  navItem: {
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 8
  },
  navText: {
    fontSize: 12,
    color: '#64748B'
  },
  navTextActive: {
    color: '#0284C7',
    fontWeight: 'bold'
  },
  chatBubble: {
    padding: 12,
    borderRadius: 8,
    marginBottom: 8,
    maxWidth: '85%'
  },
  userBubble: {
    backgroundColor: '#E0F2FE',
    alignSelf: 'flex-end'
  },
  aiBubble: {
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#E2E8F0',
    alignSelf: 'flex-start'
  },
  disclaimerBanner: {
    fontSize: 11,
    color: '#92400E',
    backgroundColor: '#FFFBEB',
    padding: 8,
    borderRadius: 6,
    borderWidth: 1,
    borderColor: '#FDE68A',
    marginBottom: 8
  },
  avatarLarge: {
    width: 60,
    height: 60,
    borderRadius: 30,
    backgroundColor: '#0284C7',
    justifyContent: 'center',
    alignItems: 'center'
  },
  avatarLargeText: {
    color: '#FFFFFF',
    fontSize: 24,
    fontWeight: 'bold'
  }
});
