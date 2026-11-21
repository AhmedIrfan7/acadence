package com.acadence.employee;

public class Staff extends Employee {
    public static final int MAX_MEDICAL = 115000;
    public static final int MAX_BONUS = 40000;

    private int tax;
    private int medicalAllowance;
    private int pension;
    private int bonus;

    public Staff(int empNo, String name, String address,
                 String city, int salary, String jobTitle,
                 int tax, int medicalAllowance, int pension,
                 int bonus) {
        super(empNo, name, address, city, salary, jobTitle);
        if (medicalAllowance > MAX_MEDICAL) {
            medicalAllowance = MAX_MEDICAL;
        }
        if (bonus > MAX_BONUS) {
            bonus = MAX_BONUS;
        }
        this.tax = tax;
        this.medicalAllowance = medicalAllowance;
        this.pension = pension;
        this.bonus = bonus;
    }

    @Override
    public String getCategory() {
        return "Staff";
    }

    @Override
    public int getGrossSalary() {
        return getSalary() + medicalAllowance + bonus;
    }

    @Override
    public int getNetSalary() {
        return getGrossSalary() - tax - pension;
    }

    @Override
    public void display() {
        super.display();
        System.out.printf("Medical Allowance: %,d%n", medicalAllowance);
        System.out.printf("Bonus: %,d%n", bonus);
        System.out.printf("Gross Salary: %,d%n", getGrossSalary());
        System.out.printf("Net Salary: %,d%n", getNetSalary());
        System.out.printf("Tax: %,d%n", tax);
        System.out.printf("Pension: %,d%n", pension);
    }
}
