package com.acadence.employee;

public abstract class Employee {
    private int empNo;
    private String name;
    private String address;
    private String city;
    private int salary;
    private String jobTitle;

    public Employee(int empNo, String name, String address,
                    String city, int salary, String jobTitle) {
        this.empNo = empNo;
        this.name = name;
        this.address = address;
        this.city = city;
        this.salary = salary;
        this.jobTitle = jobTitle;
    }

    public abstract String getCategory();

    public abstract int getGrossSalary();

    public abstract int getNetSalary();

    public void display() {
        System.out.println("Employee name: " + name);
        System.out.println("Job Title: " + jobTitle);
        System.out.printf("Salary: %,d%n", salary);
    }

    public int getEmpNo() {
        return empNo;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public int getSalary() {
        return salary;
    }

    public String getJobTitle() {
        return jobTitle;
    }
}
