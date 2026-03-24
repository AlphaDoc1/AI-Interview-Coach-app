-- ============================================
-- AI Interview Coach — Supabase Migration
-- Run this in your Supabase SQL Editor
-- ============================================

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ============================================
-- 1. PROFILES TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================
-- 2. SESSIONS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS sessions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id UUID NOT NULL REFERENCES profiles(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    company TEXT NOT NULL,
    domain TEXT NOT NULL,
    resume_url TEXT,
    aptitude_score REAL DEFAULT 0,
    coding_score REAL DEFAULT 0,
    interview_score REAL DEFAULT 0,
    feedback JSONB,
    status TEXT NOT NULL DEFAULT 'in_progress',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_sessions_user_id ON sessions(user_id);
CREATE INDEX idx_sessions_status ON sessions(status);

-- ============================================
-- 3. QUESTIONS TABLE
-- ============================================
CREATE TABLE IF NOT EXISTS questions (
    id UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    company TEXT NOT NULL,
    domain TEXT NOT NULL,
    round_type TEXT NOT NULL CHECK (round_type IN ('aptitude', 'coding', 'interview')),
    question_text TEXT NOT NULL,
    options JSONB,
    correct_answer TEXT,
    difficulty TEXT DEFAULT 'medium',
    hints TEXT,
    expected_answer TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_questions_company_domain ON questions(company, domain);
CREATE INDEX idx_questions_round_type ON questions(round_type);
CREATE INDEX idx_questions_company_domain_round ON questions(company, domain, round_type);

-- ============================================
-- 4. ROW LEVEL SECURITY
-- ============================================

-- Profiles RLS
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can view own profile"
    ON profiles FOR SELECT
    USING (auth.uid() = id);

CREATE POLICY "Users can insert own profile"
    ON profiles FOR INSERT
    WITH CHECK (auth.uid() = id);

CREATE POLICY "Users can update own profile"
    ON profiles FOR UPDATE
    USING (auth.uid() = id);

-- Sessions RLS
ALTER TABLE sessions ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users can view own sessions"
    ON sessions FOR SELECT
    USING (auth.uid() = user_id);

CREATE POLICY "Users can insert own sessions"
    ON sessions FOR INSERT
    WITH CHECK (auth.uid() = user_id);

CREATE POLICY "Users can update own sessions"
    ON sessions FOR UPDATE
    USING (auth.uid() = user_id);

-- Questions: read access for all authenticated users, insert for authenticated
ALTER TABLE questions ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Authenticated users can read questions"
    ON questions FOR SELECT
    TO authenticated
    USING (true);

CREATE POLICY "Authenticated users can insert questions"
    ON questions FOR INSERT
    TO authenticated
    WITH CHECK (true);

-- ============================================
-- 5. STORAGE BUCKET FOR RESUMES
-- ============================================

-- Create the bucket if it doesn't exist
INSERT INTO storage.buckets (id, name, public) 
VALUES ('resumes', 'resumes', false)
ON CONFLICT (id) DO NOTHING;

-- Enable RLS on storage objects
ALTER TABLE storage.objects ENABLE ROW LEVEL SECURITY;

-- Allow authenticated users to upload their own resumes
CREATE POLICY "Authenticated users can upload resumes" 
ON storage.objects FOR INSERT 
TO authenticated 
WITH CHECK (bucket_id = 'resumes');

-- Allow authenticated users to view their own resumes
CREATE POLICY "Authenticated users can read resumes" 
ON storage.objects FOR SELECT 
TO authenticated 
USING (bucket_id = 'resumes');
