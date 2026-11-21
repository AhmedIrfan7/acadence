package com.acadence.employee;

public class Faculty extends Employee {
    public static final int MAX_MEDICAL = 115000;

    private int tax;
    private int medicalAllowance;
    private int pension;
    private int researchAllowance;

    public Faculty(int empNo, String name, String address,
                   String city, int salary, String jobTitle,
                   int tax, int medicalAllowance, int pension,
                   int researchAllowance) {
        super(empNo, name, address, city, salary, jobTitle);
        if (medicalAllowance > MAX_MEDICAL) {
            medicalAllowance = MAX_MEDICAL;
        }
        this.tax = tax;
        this.medicalAllowance = medicalAllowance;
        this.pension = pension;
        this.researchAllowance = researchAllowance;
    }

    @Override
    public String getCategory() {
        return "Faculty";
    }

    @Override
    public int getGrossSalary() {
        return getSalary() + medicalAllowance + researchAllowance;
    }

    @Override
    public int getNetSalary() {
        return getGrossSalary() - tax - pension;
    }

    @Override
    public void display() {
        super.display();
        System.out.printf("Medical Allowance: %,d%n", medicalAllowance);
        System.out.printf("Research Allowance: %,d%n", researchAllowance);
        System.out.printf("Gross Salary: %,d%n", getGrossSalary());
        System.out.printf("Net Salary: %,d%n", getNetSalary());
        System.out.printf("Tax: %,d%n", tax);
        System.out.printf("Pension: %,d%n", pension);
    }
}
