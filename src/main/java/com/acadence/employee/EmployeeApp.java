package com.acadence.employee;

public class EmployeeApp {

    public static void main(String[] args) {
        Employee[] employees = new Employee[9];

        employees[0] = new Faculty(101, "Ayesha Siddiqui",
                "House 12, G-10/2", "Islamabad", 450000,
                "Head of Biology", 40000, 95000, 10000, 30000);
        employees[1] = new Faculty(102, "Bilal Ahmed",
                "Satellite Town", "Rawalpindi", 400000,
                "Senior Lecturer (Chemistry)", 35000, 120000,
                8000, 20000);
        employees[2] = new Faculty(103, "Hina Tariq",
                "House 3, F-8/3", "Islamabad", 350000,
                "Lecturer (Physics)", 25000, 80000, 7000, 15000);
        employees[3] = new Faculty(104, "Usman Khalid",
                "Chaklala Scheme III", "Rawalpindi", 320000,
                "Lecturer (English)", 20000, 70000, 6000, 10000);

        employees[4] = new Staff(201, "Sara Javed",
                "House 5, I-8/4", "Islamabad", 380000,
                "Branch Manager", 30000, 100000, 9000, 40000);
        employees[5] = new Staff(202, "Kamran Yousaf",
                "Peshawar Road", "Rawalpindi", 220000,
                "Front-Desk Officer", 10000, 60000, 5000, 40000);

        employees[6] = new ResearchAssistant(301, "Fatima Noor",
                "House 8, G-9/1", "Islamabad", 180000,
                "Research Assistant (Biology)", 25000, 12000);
        employees[7] = new ResearchAssistant(302, "Ali Raza",
                "Westridge I", "Rawalpindi", 170000,
                "Research Assistant (Physics)", 20000, 8000);
        employees[8] = new ResearchAssistant(303, "Zainab Abbas",
                "House 30, E-11/2", "Islamabad", 175000,
                "Research Assistant (Mathematics)", 22000, 0);

        printCategory(employees, "Faculty");
        printCategory(employees, "Staff");
        printCategory(employees, "Research Assistant");
    }

    public static void printCategory(Employee[] employees,
                                     String category) {
        System.out.println("Category: " + category);
        for (Employee e : employees) {
            if (e.getCategory().equals(category)) {
                e.display();
                System.out.println("------------------------------------");
            }
        }
    }
}
