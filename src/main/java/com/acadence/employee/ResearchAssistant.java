package com.acadence.employee;

public class ResearchAssistant extends Employee {
    private int researchFund;
    private int overtime;

    public ResearchAssistant(int empNo, String name,
                             String address, String city,
                             int salary, String jobTitle,
                             int researchFund, int overtime) {
        super(empNo, name, address, city, salary, jobTitle);
        this.researchFund = researchFund;
        this.overtime = overtime;
    }

    @Override
    public String getCategory() {
        return "Research Assistant";
    }

    @Override
    public int getGrossSalary() {
        return getSalary() + researchFund + overtime;
    }

    @Override
    public int getNetSalary() {
        return getGrossSalary();
    }

    @Override
    public void display() {
        super.display();
        System.out.printf("Research Fund: %,d%n", researchFund);
        System.out.printf("Overtime: %,d%n", overtime);
        System.out.printf("Gross Salary: %,d%n", getGrossSalary());
        System.out.printf("Net Salary: %,d%n", getNetSalary());
    }
}
