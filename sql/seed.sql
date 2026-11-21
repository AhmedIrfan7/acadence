SET DEFINE OFF

INSERT INTO ACADEMY (ACADEMY_ID, NAME, FEE_DUE_DAY, LATE_FINE, PARTIAL_PAYMENT_ALLOWED, ATTENDANCE_EDIT_HOURS, ABSENCE_ALERT_LIMIT)
VALUES (1, 'Acadence Academy', 10, 500, 'Y', 48, 3);

INSERT INTO BRANCH (BRANCH_CODE, ACADEMY_ID, NAME, CITY, ADDRESS, PHONE, OPENING_DATE, STATUS, CREATED_BY, CREATED_AT)
VALUES ('ISB', 1, 'Acadence Islamabad', 'Islamabad', 'Plot 12, Jinnah Avenue, Blue Area', '+92511234567',
        DATE '2024-01-15', 'Active', 'admin', TIMESTAMP '2024-01-10 10:00:00');
INSERT INTO BRANCH (BRANCH_CODE, ACADEMY_ID, NAME, CITY, ADDRESS, PHONE, OPENING_DATE, STATUS, CREATED_BY, CREATED_AT)
VALUES ('RWP', 1, 'Acadence Rawalpindi', 'Rawalpindi', '45 Murree Road, Saddar', '+92515556677',
        DATE '2025-02-01', 'Active', 'admin', TIMESTAMP '2025-01-20 11:30:00');

INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS)
VALUES ('admin', 'UtAB1bS9WEmhbNfVb3jLFA==:mY8aUVwon15Cpz0RL3bThHsGfrXI6MOYbCuJvLs/Fn8=', 'Imran Siddiqui', '3740512345671', '+923001112233', 'Administrator', 'Active', 'N', 0);
INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS)
VALUES ('bm.isb', 'UtAB1bS9WEmhbNfVb3jLFA==:mY8aUVwon15Cpz0RL3bThHsGfrXI6MOYbCuJvLs/Fn8=', 'Sara Javed', '3740523456782', '+923012223344', 'BranchManager', 'Active', 'N', 0);
INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS)
VALUES ('bm.rwp', 'UtAB1bS9WEmhbNfVb3jLFA==:mY8aUVwon15Cpz0RL3bThHsGfrXI6MOYbCuJvLs/Fn8=', 'Nadia Hussain', '3740534567893', '+923023334455', 'BranchManager', 'Active', 'N', 0);
INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS)
VALUES ('ali.raza', 'UtAB1bS9WEmhbNfVb3jLFA==:mY8aUVwon15Cpz0RL3bThHsGfrXI6MOYbCuJvLs/Fn8=', 'Ali Raza', '3740545678904', '+923034445566', 'Teacher', 'Active', 'N', 0);
INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS)
VALUES ('sana.khan', 'UtAB1bS9WEmhbNfVb3jLFA==:mY8aUVwon15Cpz0RL3bThHsGfrXI6MOYbCuJvLs/Fn8=', 'Sana Khan', '3740556789015', '+923045556677', 'Teacher', 'Active', 'N', 0);
INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS)
VALUES ('fdo.isb', 'UtAB1bS9WEmhbNfVb3jLFA==:mY8aUVwon15Cpz0RL3bThHsGfrXI6MOYbCuJvLs/Fn8=', 'Bilal Ahmed', '3740567890126', '+923056667788', 'FrontDeskOfficer', 'Active', 'N', 0);
INSERT INTO STAFF_ACCOUNT (USERNAME, PASSWORD_HASH, FULL_NAME, CNIC, MOBILE, ROLE, STATUS, MUST_CHANGE_PASSWORD, FAILED_ATTEMPTS)
VALUES ('fdo.rwp', 'UtAB1bS9WEmhbNfVb3jLFA==:mY8aUVwon15Cpz0RL3bThHsGfrXI6MOYbCuJvLs/Fn8=', 'Hira Malik', '3740578901237', '+923067778899', 'FrontDeskOfficer', 'Active', 'N', 0);

INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('admin', 'ISB');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('admin', 'RWP');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('bm.isb', 'ISB');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('bm.rwp', 'RWP');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('ali.raza', 'ISB');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('ali.raza', 'RWP');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('sana.khan', 'ISB');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('fdo.isb', 'ISB');
INSERT INTO STAFF_BRANCH (USERNAME, BRANCH_CODE) VALUES ('fdo.rwp', 'RWP');

BEGIN
    FOR r IN (SELECT 'Teacher' AS ROLE, COLUMN_VALUE AS UC FROM TABLE(SYS.ODCIVARCHAR2LIST('UC-05', 'UC-06', 'UC-07', 'UC-15'))
              UNION ALL
              SELECT 'FrontDeskOfficer', COLUMN_VALUE FROM TABLE(SYS.ODCIVARCHAR2LIST('UC-04', 'UC-09', 'UC-10', 'UC-11', 'UC-12', 'UC-14', 'UC-15'))
              UNION ALL
              SELECT 'BranchManager', COLUMN_VALUE FROM TABLE(SYS.ODCIVARCHAR2LIST('UC-03', 'UC-04', 'UC-05', 'UC-06', 'UC-07', 'UC-08', 'UC-09',
                                                                                    'UC-10', 'UC-11', 'UC-12', 'UC-13', 'UC-14', 'UC-15'))
              UNION ALL
              SELECT 'Administrator', COLUMN_VALUE FROM TABLE(SYS.ODCIVARCHAR2LIST('UC-01', 'UC-02', 'UC-03', 'UC-04', 'UC-05', 'UC-06', 'UC-07', 'UC-08',
                                                                                    'UC-09', 'UC-10', 'UC-11', 'UC-12', 'UC-13', 'UC-14', 'UC-15'))) LOOP
        INSERT INTO ROLE_PERMISSION (ROLE, USE_CASE_ID) VALUES (r.ROLE, r.UC);
    END LOOP;
END;
/

INSERT INTO COURSE (CODE, ACADEMY_ID, NAME, TARGET_TEST) VALUES ('MDC', 1, 'MDCAT Preparation', 'MDCAT');
INSERT INTO COURSE (CODE, ACADEMY_ID, NAME, TARGET_TEST) VALUES ('ECT', 1, 'ECAT Preparation', 'ECAT');

INSERT INTO SUBJECT (NAME) VALUES ('Biology');
INSERT INTO SUBJECT (NAME) VALUES ('Chemistry');
INSERT INTO SUBJECT (NAME) VALUES ('Physics');
INSERT INTO SUBJECT (NAME) VALUES ('English');
INSERT INTO SUBJECT (NAME) VALUES ('Logical Reasoning');
INSERT INTO SUBJECT (NAME) VALUES ('Mathematics');

INSERT INTO COURSE_SUBJECT (COURSE_CODE, SUBJECT_ID) SELECT 'MDC', SUBJECT_ID FROM SUBJECT WHERE NAME IN ('Biology', 'Chemistry', 'Physics', 'English', 'Logical Reasoning');
INSERT INTO COURSE_SUBJECT (COURSE_CODE, SUBJECT_ID) SELECT 'ECT', SUBJECT_ID FROM SUBJECT WHERE NAME IN ('Mathematics', 'Physics', 'Chemistry', 'English');

DECLARE
    v_today DATE := TRUNC(SYSDATE);
    v_start DATE := TRUNC(SYSDATE - 28, 'IW');
    v_end   DATE := ADD_MONTHS(TRUNC(SYSDATE - 28, 'IW'), 7);

    FUNCTION subj (p_name VARCHAR2) RETURN NUMBER IS
        v_id NUMBER;
    BEGIN
        SELECT SUBJECT_ID INTO v_id FROM SUBJECT WHERE NAME = p_name;
        RETURN v_id;
    END;

    PROCEDURE add_batch (p_code VARCHAR2, p_branch VARCHAR2, p_course VARCHAR2, p_name VARCHAR2,
                         p_capacity NUMBER, p_admission NUMBER, p_monthly NUMBER) IS
    BEGIN
        INSERT INTO BATCH (BATCH_CODE, BRANCH_CODE, COURSE_CODE, NAME, TYPE, START_DATE, END_DATE, CAPACITY,
                           FEE_PLAN, ADMISSION_FEE, MONTHLY_FEE, STATUS)
        VALUES (p_code, p_branch, p_course, p_name, 'Regular', v_start, v_end, p_capacity,
                'Monthly', p_admission, p_monthly, 'OpenForEnrollment');
    END;

    PROCEDURE add_slot (p_batch VARCHAR2, p_day VARCHAR2, p_start VARCHAR2, p_end VARCHAR2,
                        p_subject VARCHAR2, p_teacher VARCHAR2, p_room VARCHAR2) IS
        v_slot    NUMBER;
        v_subject NUMBER := subj(p_subject);
        d         DATE;
    BEGIN
        INSERT INTO TIMETABLE_SLOT (BATCH_CODE, SUBJECT_ID, TEACHER_USERNAME, DAY, START_TIME, END_TIME, ROOM)
        VALUES (p_batch, v_subject, p_teacher, p_day, p_start, p_end, p_room)
        RETURNING SLOT_ID INTO v_slot;
        d := v_start;
        WHILE d <= v_end LOOP
            IF TRIM(TO_CHAR(d, 'DAY', 'NLS_DATE_LANGUAGE=ENGLISH')) = p_day THEN
                INSERT INTO CLASS_SESSION (SLOT_ID, SESSION_DATE, START_TIME, STATUS)
                VALUES (v_slot, d, p_start, CASE WHEN d < v_today THEN 'Held' ELSE 'Scheduled' END);
            END IF;
            d := d + 1;
        END LOOP;
    END;

    PROCEDURE add_student (p_batch VARCHAR2, p_idx NUMBER, p_name VARCHAR2, p_father VARCHAR2, p_gender VARCHAR2,
                           p_address VARCHAR2, p_qualification VARCHAR2, p_cnic VARCHAR2, p_phone VARCHAR2,
                           p_discount NUMBER) IS
        v_branch   VARCHAR2(5);
        v_target   VARCHAR2(20);
        v_guardian NUMBER;
        v_roll     VARCHAR2(20);
        v_enrolled DATE := v_start - 7 + MOD(p_idx, 5);
    BEGIN
        SELECT b.BRANCH_CODE, c.TARGET_TEST INTO v_branch, v_target
          FROM BATCH b JOIN COURSE c ON c.CODE = b.COURSE_CODE
         WHERE b.BATCH_CODE = p_batch;
        BEGIN
            SELECT GUARDIAN_ID INTO v_guardian FROM GUARDIAN WHERE PHONE = p_phone;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                INSERT INTO GUARDIAN (NAME, RELATIONSHIP, PHONE, CONSENT_GIVEN)
                VALUES (p_father, 'Father', p_phone, 'Y')
                RETURNING GUARDIAN_ID INTO v_guardian;
        END;
        v_roll := v_branch || '-' || TO_CHAR(v_enrolled, 'YY') || '-' || LPAD(ROLL_NO_SEQ.NEXTVAL, 5, '0');
        INSERT INTO STUDENT (ROLL_NO, GUARDIAN_ID, NAME, FATHER_NAME, DATE_OF_BIRTH, GENDER, ADDRESS,
                             PREVIOUS_QUALIFICATION, TARGET_TEST, B_FORM_OR_CNIC)
        VALUES (v_roll, v_guardian, p_name, p_father, ADD_MONTHS(v_today, -(12 * 17 + 7 * p_idx)) - 11 * p_idx, p_gender,
                p_address, p_qualification, v_target, p_cnic);
        INSERT INTO ENROLLMENT (ROLL_NO, BATCH_CODE, ENROLLED_ON, STATUS, DISCOUNT_PERCENT)
        VALUES (v_roll, p_batch, v_enrolled, 'Active', p_discount);
    END;
BEGIN
    add_batch('ISB-MDC-R-26', 'ISB', 'MDC', 'MDCAT Regular 2026', 40, 5000, 12000);
    add_batch('RWP-MDC-R-26', 'RWP', 'MDC', 'MDCAT Regular 2026', 30, 5000, 11000);
    add_batch('ISB-ECT-R-26', 'ISB', 'ECT', 'ECAT Regular 2026', 30, 5000, 10000);

    add_slot('ISB-MDC-R-26', 'MONDAY',    '16:00', '17:30', 'Biology',           'sana.khan', 'Room 1');
    add_slot('ISB-MDC-R-26', 'MONDAY',    '17:45', '19:15', 'Chemistry',         'ali.raza',  'Room 1');
    add_slot('ISB-MDC-R-26', 'TUESDAY',   '16:00', '17:30', 'Physics',           'ali.raza',  'Room 1');
    add_slot('ISB-MDC-R-26', 'TUESDAY',   '17:45', '19:15', 'Biology',           'sana.khan', 'Room 1');
    add_slot('ISB-MDC-R-26', 'WEDNESDAY', '16:00', '17:30', 'Chemistry',         'ali.raza',  'Room 1');
    add_slot('ISB-MDC-R-26', 'WEDNESDAY', '17:45', '19:15', 'English',           'sana.khan', 'Room 1');
    add_slot('ISB-MDC-R-26', 'THURSDAY',  '16:00', '17:30', 'Biology',           'sana.khan', 'Room 1');
    add_slot('ISB-MDC-R-26', 'THURSDAY',  '17:45', '19:15', 'Physics',           'ali.raza',  'Room 1');
    add_slot('ISB-MDC-R-26', 'FRIDAY',    '16:00', '17:30', 'Chemistry',         'ali.raza',  'Room 1');
    add_slot('ISB-MDC-R-26', 'FRIDAY',    '17:45', '19:15', 'Logical Reasoning', 'sana.khan', 'Room 1');
    add_slot('ISB-MDC-R-26', 'SATURDAY',  '16:00', '17:30', 'Biology',           'sana.khan', 'Room 1');
    add_slot('ISB-MDC-R-26', 'SATURDAY',  '17:45', '19:15', 'Physics',           'ali.raza',  'Room 1');

    add_slot('RWP-MDC-R-26', 'MONDAY',    '09:00', '10:30', 'Chemistry',         'ali.raza',  'Room 1');
    add_slot('RWP-MDC-R-26', 'MONDAY',    '10:45', '12:15', 'Biology',           'bm.rwp',    'Room 1');
    add_slot('RWP-MDC-R-26', 'TUESDAY',   '09:00', '10:30', 'Physics',           'ali.raza',  'Room 1');
    add_slot('RWP-MDC-R-26', 'TUESDAY',   '10:45', '12:15', 'Biology',           'bm.rwp',    'Room 1');
    add_slot('RWP-MDC-R-26', 'WEDNESDAY', '09:00', '10:30', 'Chemistry',         'ali.raza',  'Room 1');
    add_slot('RWP-MDC-R-26', 'WEDNESDAY', '10:45', '12:15', 'English',           'bm.rwp',    'Room 1');
    add_slot('RWP-MDC-R-26', 'THURSDAY',  '09:00', '10:30', 'Physics',           'ali.raza',  'Room 1');
    add_slot('RWP-MDC-R-26', 'THURSDAY',  '10:45', '12:15', 'Biology',           'bm.rwp',    'Room 1');
    add_slot('RWP-MDC-R-26', 'FRIDAY',    '09:00', '10:30', 'Chemistry',         'ali.raza',  'Room 1');
    add_slot('RWP-MDC-R-26', 'FRIDAY',    '10:45', '12:15', 'Logical Reasoning', 'bm.rwp',    'Room 1');
    add_slot('RWP-MDC-R-26', 'SATURDAY',  '09:00', '10:30', 'Physics',           'ali.raza',  'Room 1');
    add_slot('RWP-MDC-R-26', 'SATURDAY',  '10:45', '12:15', 'Biology',           'bm.rwp',    'Room 1');

    add_slot('ISB-ECT-R-26', 'MONDAY',    '14:00', '15:30', 'Mathematics',       'ali.raza',  'Room 2');
    add_slot('ISB-ECT-R-26', 'TUESDAY',   '14:00', '15:30', 'Physics',           'ali.raza',  'Room 2');
    add_slot('ISB-ECT-R-26', 'WEDNESDAY', '14:00', '15:30', 'Mathematics',       'ali.raza',  'Room 2');
    add_slot('ISB-ECT-R-26', 'THURSDAY',  '14:00', '15:30', 'Chemistry',         'ali.raza',  'Room 2');
    add_slot('ISB-ECT-R-26', 'FRIDAY',    '14:00', '15:30', 'English',           'sana.khan', 'Room 2');
    add_slot('ISB-ECT-R-26', 'SATURDAY',  '14:00', '15:30', 'Mathematics',       'ali.raza',  'Room 2');

    add_student('ISB-MDC-R-26', 1,  'Ayesha Khan',   'Tariq Khan',     'Female', 'House 14, Street 5, G-10/2, Islamabad',  'FSc Pre-Medical', '6110112345671', '+923111000101', 0);
    add_student('ISB-MDC-R-26', 2,  'Muhammad Ali',  'Shahid Ali',     'Male',   'House 7, Street 22, F-8/1, Islamabad',   'FSc Pre-Medical', '6110112345672', '+923111000102', 0);
    add_student('ISB-MDC-R-26', 3,  'Fatima Zahra',  'Imtiaz Hussain', 'Female', 'House 3, Street 9, I-8/3, Islamabad',    'FSc Pre-Medical', NULL,            '+923111000103', 0);
    add_student('ISB-MDC-R-26', 4,  'Hamza Qureshi', 'Asif Qureshi',   'Male',   'House 21, Street 4, G-9/4, Islamabad',   'FSc Pre-Medical', '6110112345674', '+923111000104', 0);
    add_student('ISB-MDC-R-26', 5,  'Zainab Malik',  'Arshad Malik',   'Female', 'House 9, Street 11, G-11/1, Islamabad',  'A Levels',        NULL,            '+923111000105', 0);
    add_student('ISB-MDC-R-26', 6,  'Usman Tariq',   'Tariq Mehmood',  'Male',   'House 40, Street 2, E-11/3, Islamabad',  'FSc Pre-Medical', '6110112345676', '+923111000106', 0);
    add_student('ISB-MDC-R-26', 7,  'Mariam Iqbal',  'Javed Iqbal',    'Female', 'House 5, Street 30, F-10/2, Islamabad',  'FSc Pre-Medical', NULL,            '+923111000107', 10);
    add_student('ISB-MDC-R-26', 8,  'Ahmed Raza',    'Naveed Raza',    'Male',   'House 18, Street 6, G-13/1, Islamabad',  'FSc Pre-Medical', '6110112345678', '+923111000108', 0);
    add_student('ISB-MDC-R-26', 9,  'Hira Shah',     'Sajid Shah',     'Female', 'House 2, Street 15, I-10/4, Islamabad',  'FSc Pre-Medical', NULL,            '+923111000109', 0);
    add_student('ISB-MDC-R-26', 10, 'Bilal Hassan',  'Hassan Mahmood', 'Male',   'House 33, Street 8, G-8/2, Islamabad',   'FSc Pre-Medical', '6110112345680', '+923111000110', 0);
    add_student('ISB-MDC-R-26', 11, 'Noor Fatima',   'Khalid Pervez',  'Female', 'House 11, Street 3, F-11/4, Islamabad',  'A Levels',        NULL,            '+923111000111', 0);
    add_student('ISB-MDC-R-26', 12, 'Abdullah Butt', 'Rashid Butt',    'Male',   'House 26, Street 19, G-10/4, Islamabad', 'FSc Pre-Medical', '6110112345682', '+923111000112', 25);
    add_student('ISB-MDC-R-26', 13, 'Iqra Saleem',   'Saleem Akhtar',  'Female', 'House 8, Street 7, I-9/1, Islamabad',    'FSc Pre-Medical', NULL,            '+923111000113', 0);
    add_student('ISB-MDC-R-26', 14, 'Saad Anwar',    'Anwar Ul Haq',   'Male',   'House 15, Street 12, G-6/2, Islamabad',  'FSc Pre-Medical', '6110112345684', '+923111000114', 0);
    add_student('ISB-MDC-R-26', 15, 'Laiba Nadeem',  'Nadeem Abbas',   'Female', 'House 4, Street 1, F-6/3, Islamabad',    'FSc Pre-Medical', NULL,            '+923111000115', 100);

    add_student('RWP-MDC-R-26', 1,  'Areeba Noor',   'Noor Ahmed',     'Female', 'House 12, Lane 3, Satellite Town, Rawalpindi',  'FSc Pre-Medical', '3740612345601', '+923211000201', 0);
    add_student('RWP-MDC-R-26', 2,  'Hassan Ali',    'Liaquat Ali',    'Male',   'House 44, Street 8, Westridge I, Rawalpindi',   'FSc Pre-Medical', NULL,            '+923211000202', 0);
    add_student('RWP-MDC-R-26', 3,  'Sana Riaz',     'Riaz Ahmed',     'Female', 'House 6, Block C, Chaklala III, Rawalpindi',    'FSc Pre-Medical', '3740612345603', '+923211000203', 0);
    add_student('RWP-MDC-R-26', 4,  'Umar Farooq',   'Farooq Azam',    'Male',   'House 19, Street 2, Bahria Town, Rawalpindi',   'A Levels',        NULL,            '+923211000204', 15);
    add_student('RWP-MDC-R-26', 5,  'Kinza Javed',   'Javed Akhtar',   'Female', 'House 3, Lane 7, Peshawar Road, Rawalpindi',    'FSc Pre-Medical', '3740612345605', '+923211000205', 0);
    add_student('RWP-MDC-R-26', 6,  'Talha Mehmood', 'Mehmood Khan',   'Male',   'House 27, Street 5, Gulraiz, Rawalpindi',       'FSc Pre-Medical', NULL,            '+923211000206', 0);
    add_student('RWP-MDC-R-26', 7,  'Eman Zafar',    'Zafar Iqbal',    'Female', 'House 10, Block B, Satellite Town, Rawalpindi', 'FSc Pre-Medical', '3740612345607', '+923211000207', 0);
    add_student('RWP-MDC-R-26', 8,  'Danish Kamal',  'Kamal Hussain',  'Male',   'House 31, Street 9, Adiala Road, Rawalpindi',   'FSc Pre-Medical', NULL,            '+923211000208', 0);
    add_student('RWP-MDC-R-26', 9,  'Rida Aslam',    'Aslam Pervaiz',  'Female', 'House 8, Lane 1, Askari 14, Rawalpindi',        'FSc Pre-Medical', '3740612345609', '+923211000209', 0);
    add_student('RWP-MDC-R-26', 10, 'Fahad Mir',     'Mir Afzal',      'Male',   'House 22, Street 4, Dhok Kala Khan, Rawalpindi', 'FSc Pre-Medical', NULL,           '+923211000210', 0);
    add_student('RWP-MDC-R-26', 11, 'Maham Shahid',  'Shahid Mehmood', 'Female', 'House 5, Street 13, Morgah, Rawalpindi',        'FSc Pre-Medical', '3740612345611', '+923211000211', 0);
    add_student('RWP-MDC-R-26', 12, 'Waleed Akram',  'Akram Khan',     'Male',   'House 16, Block D, Saddar, Rawalpindi',         'FSc Pre-Medical', NULL,            '+923211000212', 0);

    add_student('ISB-ECT-R-26', 1,  'Zara Qureshi',  'Asif Qureshi',   'Female', 'House 21, Street 4, G-9/4, Islamabad',   'FSc Pre-Engineering', '6110112345691', '+923111000104', 0);
    add_student('ISB-ECT-R-26', 2,  'Ali Hamza',     'Hamza Shafiq',   'Male',   'House 13, Street 10, G-11/3, Islamabad', 'FSc Pre-Engineering', NULL,            '+923111000302', 0);
    add_student('ISB-ECT-R-26', 3,  'Taimoor Khan',  'Imran Khan',     'Male',   'House 29, Street 6, F-7/4, Islamabad',   'FSc Pre-Engineering', '6110112345693', '+923111000303', 0);
    add_student('ISB-ECT-R-26', 4,  'Ayan Siddiqui', 'Faisal Siddiqui', 'Male',  'House 1, Street 17, I-8/2, Islamabad',   'A Levels',            NULL,            '+923111000304', 0);
    add_student('ISB-ECT-R-26', 5,  'Hafsa Rauf',    'Abdul Rauf',     'Female', 'House 36, Street 3, G-7/1, Islamabad',   'FSc Pre-Engineering', '6110112345695', '+923111000305', 0);
    add_student('ISB-ECT-R-26', 6,  'Shayan Ahmed',  'Waqar Ahmed',    'Male',   'House 20, Street 21, E-7, Islamabad',    'FSc Pre-Engineering', NULL,            '+923111000306', 20);
    add_student('ISB-ECT-R-26', 7,  'Moiz Hussain',  'Altaf Hussain',  'Male',   'House 17, Street 2, G-10/1, Islamabad',  'FSc Pre-Engineering', '6110112345697', '+923111000307', 0);
    add_student('ISB-ECT-R-26', 8,  'Anaya Shafqat', 'Shafqat Ali',    'Female', 'House 9, Street 14, F-10/3, Islamabad',  'FSc Pre-Engineering', NULL,            '+923111000308', 0);
    add_student('ISB-ECT-R-26', 9,  'Rayyan Akhtar', 'Pervez Akhtar',  'Male',   'House 24, Street 5, I-10/1, Islamabad',  'FSc Pre-Engineering', '6110112345699', '+923111000309', 0);
    add_student('ISB-ECT-R-26', 10, 'Mahnoor Ilyas', 'Ilyas Ahmed',    'Female', 'House 6, Street 8, G-14/4, Islamabad',   'FSc Pre-Engineering', NULL,            '+923111000310', 0);
END;
/

DECLARE
    v_today   DATE := TRUNC(SYSDATE);
    v_month   DATE;
    v_fee     NUMBER;
    v_no      VARCHAR2(20);
    v_status  VARCHAR2(20);
    v_paid    NUMBER;
    v_fdo     VARCHAR2(40);
    v_method  VARCHAR2(20);
    v_ref     VARCHAR2(40);

    PROCEDURE pay (p_voucher VARCHAR2, p_branch VARCHAR2, p_amount NUMBER, p_method VARCHAR2, p_ref VARCHAR2,
                   p_paid_at TIMESTAMP, p_by VARCHAR2) IS
        v_receipt VARCHAR2(20) := p_branch || '-R-' || LPAD(RECEIPT_NO_SEQ.NEXTVAL, 6, '0');
    BEGIN
        INSERT INTO PAYMENT (RECEIPT_NO, AMOUNT, METHOD, REFERENCE, PAID_AT, RECEIVED_BY)
        VALUES (v_receipt, p_amount, p_method, p_ref, p_paid_at, p_by);
        INSERT INTO PAYMENT_VOUCHER (RECEIPT_NO, VOUCHER_NO, AMOUNT_APPLIED) VALUES (v_receipt, p_voucher, p_amount);
    END;
BEGIN
    FOR e IN (SELECT en.ROLL_NO, en.BATCH_CODE, en.ENROLLED_ON, en.DISCOUNT_PERCENT, b.BRANCH_CODE,
                     b.ADMISSION_FEE, b.MONTHLY_FEE,
                     ROW_NUMBER() OVER (PARTITION BY en.BATCH_CODE ORDER BY en.ROLL_NO) AS IDX
                FROM ENROLLMENT en JOIN BATCH b ON b.BATCH_CODE = en.BATCH_CODE
               ORDER BY en.ROLL_NO) LOOP
        v_fdo := 'fdo.' || LOWER(e.BRANCH_CODE);
        v_fee := ROUND(e.MONTHLY_FEE * (100 - e.DISCOUNT_PERCENT) / 100);

        v_month := TRUNC(e.ENROLLED_ON, 'MM');
        v_no := e.BRANCH_CODE || '-' || TO_CHAR(v_month, 'YYYYMM') || '-' || LPAD(VOUCHER_NO_SEQ.NEXTVAL, 4, '0');
        INSERT INTO FEE_VOUCHER (VOUCHER_NO, ROLL_NO, BILLING_MONTH, ISSUE_DATE, DUE_DATE, TOTAL_AMOUNT, STATUS)
        VALUES (v_no, e.ROLL_NO, v_month, e.ENROLLED_ON, e.ENROLLED_ON + 7, e.ADMISSION_FEE + v_fee, 'Paid');
        INSERT INTO VOUCHER_LINE_ITEM (VOUCHER_NO, DESCRIPTION, AMOUNT) VALUES (v_no, 'Admission fee', e.ADMISSION_FEE);
        INSERT INTO VOUCHER_LINE_ITEM (VOUCHER_NO, DESCRIPTION, AMOUNT) VALUES (v_no, 'Monthly fee', v_fee);
        pay(v_no, e.BRANCH_CODE, e.ADMISSION_FEE + v_fee, 'Cash', NULL,
            CAST(e.ENROLLED_ON AS TIMESTAMP) + INTERVAL '11' HOUR, v_fdo);

        v_month := ADD_MONTHS(v_month, 1);
        WHILE v_month <= TRUNC(v_today, 'MM') AND v_fee > 0 LOOP
            v_status := 'Paid';
            IF v_month = TRUNC(v_today, 'MM') THEN
                IF (e.BATCH_CODE = 'ISB-MDC-R-26' AND e.IDX IN (3, 8, 13))
                   OR (e.BATCH_CODE = 'RWP-MDC-R-26' AND e.IDX IN (5, 11))
                   OR (e.BATCH_CODE = 'ISB-ECT-R-26' AND e.IDX = 4) THEN
                    v_status := 'Unpaid';
                ELSIF (e.BATCH_CODE = 'ISB-MDC-R-26' AND e.IDX = 10) OR (e.BATCH_CODE = 'ISB-ECT-R-26' AND e.IDX = 9) THEN
                    v_status := 'PartlyPaid';
                END IF;
            END IF;
            v_no := e.BRANCH_CODE || '-' || TO_CHAR(v_month, 'YYYYMM') || '-' || LPAD(VOUCHER_NO_SEQ.NEXTVAL, 4, '0');
            INSERT INTO FEE_VOUCHER (VOUCHER_NO, ROLL_NO, BILLING_MONTH, ISSUE_DATE, DUE_DATE, TOTAL_AMOUNT, STATUS)
            VALUES (v_no, e.ROLL_NO, v_month, v_month, v_month + 9, v_fee, v_status);
            IF e.DISCOUNT_PERCENT > 0 THEN
                INSERT INTO VOUCHER_LINE_ITEM (VOUCHER_NO, DESCRIPTION, AMOUNT)
                VALUES (v_no, 'Monthly fee ' || e.BATCH_CODE || ' (' || e.DISCOUNT_PERCENT || '% discount)', v_fee);
            ELSE
                INSERT INTO VOUCHER_LINE_ITEM (VOUCHER_NO, DESCRIPTION, AMOUNT)
                VALUES (v_no, 'Monthly fee ' || e.BATCH_CODE, v_fee);
            END IF;

            IF v_status = 'Paid' OR v_status = 'PartlyPaid' THEN
                v_paid := v_fee;
                IF v_status = 'PartlyPaid' THEN
                    v_paid := ROUND(v_fee / 2);
                END IF;
                v_method := CASE MOD(e.IDX, 3) WHEN 0 THEN 'Bank' WHEN 1 THEN 'Cash' ELSE 'MobileWallet' END;
                v_ref := CASE v_method WHEN 'Bank' THEN 'IBFT-' || REPLACE(v_no, '-', '')
                                       WHEN 'MobileWallet' THEN 'JC-' || REPLACE(v_no, '-', '') END;
                pay(v_no, e.BRANCH_CODE, v_paid, v_method, v_ref,
                    CAST(LEAST(v_month + 2 + MOD(e.IDX, 5), v_today) AS TIMESTAMP) + INTERVAL '10' HOUR, v_fdo);
            END IF;

            IF v_status <> 'Paid' THEN
                INSERT INTO NOTIFICATION (TYPE, ROLL_NO, MESSAGE, CREATED_AT, STATUS)
                VALUES ('FeeDue', e.ROLL_NO,
                        'Fee voucher ' || v_no || ' of Rs ' || v_fee || ' is due on ' || TO_CHAR(v_month + 9, 'DD Mon YYYY'),
                        CAST(v_month AS TIMESTAMP) + INTERVAL '9' HOUR, 'Open');
            END IF;
            v_month := ADD_MONTHS(v_month, 1);
        END LOOP;
    END LOOP;
END;
/

DECLARE
    v_start  DATE := TRUNC(SYSDATE - 28, 'IW');
    v_status VARCHAR2(20);
    v_value  NUMBER;
    v_last   DATE;
BEGIN
    FOR s IN (SELECT cs.SESSION_ID, cs.SESSION_DATE, ts.SLOT_ID, ts.BATCH_CODE, ts.TEACHER_USERNAME, ts.END_TIME
                FROM CLASS_SESSION cs JOIN TIMETABLE_SLOT ts ON ts.SLOT_ID = cs.SLOT_ID
               WHERE cs.STATUS = 'Held') LOOP
        FOR st IN (SELECT ROLL_NO, ROW_NUMBER() OVER (ORDER BY ROLL_NO) AS IDX
                     FROM ENROLLMENT
                    WHERE BATCH_CODE = s.BATCH_CODE AND STATUS = 'Active' AND ENROLLED_ON <= s.SESSION_DATE) LOOP
            v_value := MOD(st.IDX * 7 + (s.SESSION_DATE - v_start) * 3 + s.SLOT_ID, 29);
            IF s.BATCH_CODE = 'ISB-MDC-R-26' AND st.IDX = 3 AND MOD(s.SESSION_DATE - v_start, 3) = 0 THEN
                v_status := 'Absent';
            ELSIF v_value IN (0, 1) THEN
                v_status := 'Absent';
            ELSIF v_value = 2 THEN
                v_status := 'Late';
            ELSIF v_value = 3 THEN
                v_status := 'Leave';
            ELSE
                v_status := 'Present';
            END IF;
            INSERT INTO ATTENDANCE_RECORD (SESSION_ID, ROLL_NO, STATUS, MARKED_AT, MARKED_BY)
            VALUES (s.SESSION_ID, st.ROLL_NO, v_status,
                    TO_TIMESTAMP(TO_CHAR(s.SESSION_DATE, 'YYYY-MM-DD') || ' ' || s.END_TIME, 'YYYY-MM-DD HH24:MI'),
                    s.TEACHER_USERNAME);
        END LOOP;
    END LOOP;

    SELECT MAX(SESSION_DATE) INTO v_last FROM CLASS_SESSION WHERE STATUS = 'Held';
    INSERT INTO NOTIFICATION (TYPE, ROLL_NO, MESSAGE, CREATED_AT, STATUS)
    SELECT 'Absence', ar.ROLL_NO,
           'Absent from ' || sb.NAME || ' class (' || ts.BATCH_CODE || ') on ' || TO_CHAR(cs.SESSION_DATE, 'DD Mon YYYY'),
           ar.MARKED_AT, 'Open'
      FROM ATTENDANCE_RECORD ar
      JOIN CLASS_SESSION cs ON cs.SESSION_ID = ar.SESSION_ID
      JOIN TIMETABLE_SLOT ts ON ts.SLOT_ID = cs.SLOT_ID
      JOIN SUBJECT sb ON sb.SUBJECT_ID = ts.SUBJECT_ID
     WHERE cs.SESSION_DATE = v_last
       AND ar.STATUS = 'Absent';
END;
/

DECLARE
    v_today  DATE := TRUNC(SYSDATE);
    v_test   NUMBER;
    v_sheet  NUMBER;
    v_result NUMBER;
    v_total  NUMBER;
    v_k      NUMBER;
    v_absent CHAR(1);
    v_correct NUMBER;
    v_wrong   NUMBER;
    v_log    NUMBER;

    PROCEDURE add_test_subject (p_test NUMBER, p_subject VARCHAR2, p_mcqs NUMBER, p_marks NUMBER) IS
    BEGIN
        INSERT INTO TEST_SUBJECT (TEST_ID, SUBJECT_ID, MCQ_COUNT, MAX_MARKS)
        SELECT p_test, SUBJECT_ID, p_mcqs, p_mcqs * p_marks FROM SUBJECT WHERE NAME = p_subject;
    END;
BEGIN
    INSERT INTO TEST (TITLE, TYPE, TEST_DATE, START_TIME, DURATION_MINUTES, SYLLABUS, MARKS_PER_CORRECT,
                      DEDUCTION_PER_WRONG, STATUS, CREATED_BY)
    VALUES ('MDCAT Full Mock 1', 'FullMock', v_today - 7, '10:00', 180, 'Complete MDCAT syllabus (PMDC 2026)', 1, 0,
            'Held', 'admin')
    RETURNING TEST_ID INTO v_test;
    INSERT INTO TEST_BATCH (TEST_ID, BATCH_CODE) VALUES (v_test, 'ISB-MDC-R-26');
    INSERT INTO TEST_BATCH (TEST_ID, BATCH_CODE) VALUES (v_test, 'RWP-MDC-R-26');
    add_test_subject(v_test, 'Biology', 81, 1);
    add_test_subject(v_test, 'Chemistry', 45, 1);
    add_test_subject(v_test, 'Physics', 36, 1);
    add_test_subject(v_test, 'English', 9, 1);
    add_test_subject(v_test, 'Logical Reasoning', 9, 1);

    FOR b IN (SELECT COLUMN_VALUE AS BATCH_CODE FROM TABLE(SYS.ODCIVARCHAR2LIST('ISB-MDC-R-26', 'RWP-MDC-R-26'))) LOOP
        INSERT INTO MARKS_SHEET (TEST_ID, BATCH_CODE, STATUS, SUBMITTED_AT)
        VALUES (v_test, b.BATCH_CODE, 'Submitted', CAST(v_today - 5 AS TIMESTAMP) + INTERVAL '15' HOUR)
        RETURNING SHEET_ID INTO v_sheet;
        FOR st IN (SELECT ROLL_NO, ROW_NUMBER() OVER (ORDER BY ROLL_NO) AS IDX
                     FROM ENROLLMENT WHERE BATCH_CODE = b.BATCH_CODE) LOOP
            IF b.BATCH_CODE = 'ISB-MDC-R-26' THEN
                v_k := CASE st.IDX WHEN 5 THEN 4 ELSE st.IDX END;
                v_absent := CASE st.IDX WHEN 9 THEN 'Y' ELSE 'N' END;
            ELSE
                v_k := st.IDX + 2;
                v_absent := CASE st.IDX WHEN 7 THEN 'Y' ELSE 'N' END;
            END IF;
            INSERT INTO TEST_RESULT (SHEET_ID, ROLL_NO, TOTAL_SCORE, ABSENT)
            VALUES (v_sheet, st.ROLL_NO, NULL, v_absent)
            RETURNING RESULT_ID INTO v_result;
            IF v_absent = 'N' THEN
                v_total := 0;
                FOR ts IN (SELECT t.TEST_SUBJECT_ID, s.NAME FROM TEST_SUBJECT t JOIN SUBJECT s ON s.SUBJECT_ID = t.SUBJECT_ID
                            WHERE t.TEST_ID = v_test) LOOP
                    IF ts.NAME = 'Biology' THEN
                        v_correct := 70 - MOD(v_k * 7, 23);  v_wrong := MOD(v_k * 3, 6);
                    ELSIF ts.NAME = 'Chemistry' THEN
                        v_correct := 40 - MOD(v_k * 5, 17);  v_wrong := MOD(v_k, 5);
                    ELSIF ts.NAME = 'Physics' THEN
                        v_correct := 31 - MOD(v_k * 3, 13);  v_wrong := MOD(v_k, 4);
                    ELSIF ts.NAME = 'English' THEN
                        v_correct := 8 - MOD(v_k, 4);        v_wrong := MOD(v_k, 2);
                    ELSE
                        v_correct := 8 - MOD(v_k * 2, 5);    v_wrong := MOD(v_k + 1, 2);
                    END IF;
                    INSERT INTO SUBJECT_SCORE (RESULT_ID, TEST_SUBJECT_ID, CORRECT, WRONG, SCORE)
                    VALUES (v_result, ts.TEST_SUBJECT_ID, v_correct, v_wrong, v_correct);
                    v_total := v_total + v_correct;
                END LOOP;
                UPDATE TEST_RESULT SET TOTAL_SCORE = v_total WHERE RESULT_ID = v_result;
            END IF;
        END LOOP;
    END LOOP;

    FINALIZE_TEST(v_test);

    FOR r IN (SELECT tr.ROLL_NO, b.BRANCH_CODE, st.GUARDIAN_ID,
                     ROW_NUMBER() OVER (PARTITION BY ms.BATCH_CODE ORDER BY tr.ROLL_NO) AS IDX
                FROM TEST_RESULT tr
                JOIN MARKS_SHEET ms ON ms.SHEET_ID = tr.SHEET_ID
                JOIN BATCH b ON b.BATCH_CODE = ms.BATCH_CODE
                JOIN STUDENT st ON st.ROLL_NO = tr.ROLL_NO
               WHERE ms.TEST_ID = v_test AND tr.ABSENT = 'N') LOOP
        IF r.IDX <= 2 THEN
            INSERT INTO NOTIFICATION (TYPE, ROLL_NO, MESSAGE, CREATED_AT, STATUS)
            VALUES ('NewResult', r.ROLL_NO, 'Result of MDCAT Full Mock 1 is ready',
                    CAST(v_today - 4 AS TIMESTAMP) + INTERVAL '12' HOUR, 'Open');
        ELSE
            INSERT INTO CONTACT_LOG (GUARDIAN_ID, LOGGED_BY, CALLED_AT, REASON, OUTCOME, NOTES)
            VALUES (r.GUARDIAN_ID, 'fdo.' || LOWER(r.BRANCH_CODE), CAST(v_today - 3 AS TIMESTAMP) + NUMTODSINTERVAL(10 * 60 + 7 * r.IDX, 'MINUTE'),
                    'NewResult', 'Reached', 'Result and rank shared with guardian')
            RETURNING LOG_ID INTO v_log;
            INSERT INTO NOTIFICATION (TYPE, ROLL_NO, MESSAGE, CREATED_AT, STATUS, CONTACT_LOG_ID)
            VALUES ('NewResult', r.ROLL_NO, 'Result of MDCAT Full Mock 1 is ready',
                    CAST(v_today - 4 AS TIMESTAMP) + INTERVAL '12' HOUR, 'Resolved', v_log);
        END IF;
    END LOOP;

    INSERT INTO TEST (TITLE, TYPE, TEST_DATE, START_TIME, DURATION_MINUTES, SYLLABUS, MARKS_PER_CORRECT,
                      DEDUCTION_PER_WRONG, STATUS, CREATED_BY)
    VALUES ('ECAT Physics Diagnostic', 'Diagnostic', v_today - 3, '14:00', 60, 'Mechanics and motion, chapters 1 to 4', 4, 1,
            'Held', 'ali.raza')
    RETURNING TEST_ID INTO v_test;
    INSERT INTO TEST_BATCH (TEST_ID, BATCH_CODE) VALUES (v_test, 'ISB-ECT-R-26');
    add_test_subject(v_test, 'Physics', 30, 4);

    INSERT INTO TEST (TITLE, TYPE, TEST_DATE, START_TIME, DURATION_MINUTES, SYLLABUS, MARKS_PER_CORRECT,
                      DEDUCTION_PER_WRONG, STATUS, CREATED_BY)
    VALUES ('MDCAT Biology Unit Test', 'Subject', v_today + 5, '16:00', 45, 'Cell biology and biological molecules', 1, 0.25,
            'Scheduled', 'sana.khan')
    RETURNING TEST_ID INTO v_test;
    INSERT INTO TEST_BATCH (TEST_ID, BATCH_CODE) VALUES (v_test, 'ISB-MDC-R-26');
    add_test_subject(v_test, 'Biology', 40, 1);
    INSERT INTO NOTIFICATION (TYPE, RECIPIENT_USERNAME, MESSAGE, CREATED_AT, STATUS)
    VALUES ('StaffNotice', 'sana.khan', 'Upcoming test: MDCAT Biology Unit Test on ' || TO_CHAR(v_today + 5, 'DD Mon YYYY') || ' (ISB-MDC-R-26)',
            SYSTIMESTAMP - INTERVAL '1' DAY, 'Open');
    INSERT INTO NOTIFICATION (TYPE, RECIPIENT_USERNAME, MESSAGE, CREATED_AT, STATUS)
    VALUES ('StaffNotice', 'ali.raza', 'Upcoming test: MDCAT Biology Unit Test on ' || TO_CHAR(v_today + 5, 'DD Mon YYYY') || ' (ISB-MDC-R-26)',
            SYSTIMESTAMP - INTERVAL '1' DAY, 'Open');
END;
/

COMMIT;
