
-- =====================================================
-- DAR UL ULOOM TAYYIBIA TAHIRIA ACADEMY
-- CENTRAL ADMIN AND USER PERMISSION SYSTEM
-- =====================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. USER PROFILES
CREATE TABLE IF NOT EXISTS public.profiles (
    id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    email TEXT UNIQUE NOT NULL,
    full_name TEXT,
    role TEXT NOT NULL DEFAULT 'teacher'
        CHECK (role IN ('super_admin', 'admin', 'teacher')),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. PERMISSION CATALOG
CREATE TABLE IF NOT EXISTS public.permission_catalog (
    permission_key TEXT PRIMARY KEY,
    permission_name TEXT NOT NULL,
    description TEXT
);

INSERT INTO public.permission_catalog
(permission_key, permission_name, description)
VALUES
('manage_users', 'صارفین کا انتظام', 'صارفین بنانا اور ان کی حیثیت تبدیل کرنا'),
('manage_students', 'طلبہ کا انتظام', 'طلبہ کا اندراج اور ریکارڈ'),
('manage_teachers', 'اساتذہ کا انتظام', 'اساتذہ کا ریکارڈ اور انتظام'),
('manage_classes', 'جماعتوں کا انتظام', 'شعبہ جات اور جماعتوں کا انتظام'),
('student_attendance', 'طلبہ کی حاضری', 'طلبہ کی حاضری لگانا اور دیکھنا'),
('teacher_attendance', 'اساتذہ کی حاضری', 'اساتذہ کی حاضری کا انتظام'),
('view_teacher_attendance', 'اساتذہ کی حاضری دیکھنا', 'اساتذہ کی حاضری کا ریکارڈ'),
('quran_progress', 'قرآنی کارکردگی', 'سبق، سبقی اور منزل کا ریکارڈ'),
('fee_records', 'فیس کا انتظام', 'فیس اور رسیدوں کا ریکارڈ'),
('view_reports', 'رپورٹس', 'ادارے کی رپورٹس دیکھنا'),
('manage_settings', 'ترتیبات', 'ادارے کی ترتیبات کا انتظام')
ON CONFLICT (permission_key)
DO UPDATE SET
permission_name = EXCLUDED.permission_name,
description = EXCLUDED.description;

-- 3. ADMIN PERMISSIONS
CREATE TABLE IF NOT EXISTS public.user_permissions (
    user_id UUID NOT NULL
        REFERENCES public.profiles(id) ON DELETE CASCADE,

    permission_key TEXT NOT NULL
        REFERENCES public.permission_catalog(permission_key)
        ON DELETE CASCADE,

    is_allowed BOOLEAN NOT NULL DEFAULT FALSE,

    updated_by UUID REFERENCES auth.users(id),

    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    PRIMARY KEY (user_id, permission_key)
);

-- 4. CURRENT USER ROLE
CREATE OR REPLACE FUNCTION public.current_user_role()
RETURNS TEXT
LANGUAGE SQL
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT role
    FROM public.profiles
    WHERE id = auth.uid()
      AND is_active = TRUE
    LIMIT 1;
$$;

-- 5. CHECK PERMISSION
CREATE OR REPLACE FUNCTION public.has_permission(p_key TEXT)
RETURNS BOOLEAN
LANGUAGE SQL
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT CASE
        WHEN public.current_user_role() = 'super_admin'
            THEN TRUE

        WHEN public.current_user_role() = 'admin'
            THEN EXISTS (
                SELECT 1
                FROM public.user_permissions
                WHERE user_id = auth.uid()
                  AND permission_key = p_key
                  AND is_allowed = TRUE
            )

        ELSE FALSE
    END;
$$;

-- 6. CENTRAL ADMIN PERMISSION CONTROL
CREATE OR REPLACE FUNCTION public.set_user_permission(
    p_user_id UUID,
    p_permission_key TEXT,
    p_is_allowed BOOLEAN
)
RETURNS BOOLEAN
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    target_role TEXT;
BEGIN
    IF public.current_user_role() <> 'super_admin' THEN
        RAISE EXCEPTION 'صرف مرکزی منتظم اجازت تبدیل کر سکتا ہے';
    END IF;

    SELECT role INTO target_role
    FROM public.profiles
    WHERE id = p_user_id
      AND is_active = TRUE;

    IF target_role IS DISTINCT FROM 'admin' THEN
        RAISE EXCEPTION 'صرف فعال منتظم کو اجازت دی جا سکتی ہے';
    END IF;

    INSERT INTO public.user_permissions (
        user_id,
        permission_key,
        is_allowed,
        updated_by,
        updated_at
    )
    VALUES (
        p_user_id,
        p_permission_key,
        p_is_allowed,
        auth.uid(),
        NOW()
    )
    ON CONFLICT (user_id, permission_key)
    DO UPDATE SET
        is_allowed = EXCLUDED.is_allowed,
        updated_by = auth.uid(),
        updated_at = NOW();

    RETURN TRUE;
END;
$$;

-- 7. ROW LEVEL SECURITY
ALTER TABLE public.profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.permission_catalog ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.user_permissions ENABLE ROW LEVEL SECURITY;

-- Profiles policies
DROP POLICY IF EXISTS "users read own profile"
ON public.profiles;

CREATE POLICY "users read own profile"
ON public.profiles
FOR SELECT TO authenticated
USING (id = auth.uid());

DROP POLICY IF EXISTS "admins read profiles"
ON public.profiles;

CREATE POLICY "admins read profiles"
ON public.profiles
FOR SELECT TO authenticated
USING (
    public.current_user_role() IN ('super_admin', 'admin')
);

-- Permission catalog policies
DROP POLICY IF EXISTS "authenticated view permission catalog"
ON public.permission_catalog;

CREATE POLICY "authenticated view permission catalog"
ON public.permission_catalog
FOR SELECT TO authenticated
USING (TRUE);

-- User permissions policies
DROP POLICY IF EXISTS "Users view own permissions"
ON public.user_permissions;

CREATE POLICY "Users view own permissions"
ON public.user_permissions
FOR SELECT TO authenticated
USING (
    user_id = auth.uid()
    OR public.current_user_role() = 'super_admin'
);

DROP POLICY IF EXISTS "Super admin manages permissions"
ON public.user_permissions;

CREATE POLICY "Super admin manages permissions"
ON public.user_permissions
FOR ALL TO authenticated
USING (
    public.current_user_role() = 'super_admin'
)
WITH CHECK (
    public.current_user_role() = 'super_admin'
);

-- 8. FUNCTION ACCESS
GRANT EXECUTE ON FUNCTION public.current_user_role()
TO authenticated;

GRANT EXECUTE ON FUNCTION public.has_permission(TEXT)
TO authenticated;

GRANT EXECUTE ON FUNCTION public.set_user_permission(UUID, TEXT, BOOLEAN)
TO authenticated;

GRANT SELECT ON public.permission_catalog
TO authenticated;

GRANT SELECT ON public.user_permissions
TO authenticated;

-- =====================================================
-- END OF CENTRAL ADMIN PERMISSION SYSTEM
-- =====================================================
