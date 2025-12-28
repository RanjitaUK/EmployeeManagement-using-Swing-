package com.employee.management;


import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name="employee")
public class Employee {
	
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private int Emp_id;
	
	@Column(name="name",nullable=false)
	private String name;
	
	@Column(name="salary")
	private  int salary;
	
	@Column(name="department")
	private String department;
	
	@Column(name="designation")
	private String designation;

	public int getId() {
		return Emp_id;
	}

	public void setId(int Emp_id) {
		this.Emp_id = Emp_id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public int getSalary() {
		return salary;
	}

	public void setSalary(int salary) {
		this.salary = salary;
	}

	public String getDepartment() {
		return department;
	}

	public void setDepartment(String department) {
		this.department = department;
	}

	public String getDesignation() {
		return designation;
	}

	public void setDesignation(String designation) {
		this.designation = designation;
	}

	@Override
	public int hashCode() {
		return Objects.hash(department, designation, Emp_id, name, salary);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null)
			return false;
		if (getClass() != obj.getClass())
			return false;
		Employee other = (Employee) obj;
		return Objects.equals(department, other.department) && Objects.equals(designation, other.designation)
				&& Emp_id == other.Emp_id && Objects.equals(name, other.name) && salary == other.salary;
	}

	@Override
	public String toString() {
		return "Employee [id=" + Emp_id + ", name=" + name + ", salary=" + salary + ", department=" + department
				+ ", designation=" + designation + "]";
	}

	public Employee() {
		
	}

	public Employee(String name, int salary, String department, String designation) {
		
		this.name = name;
		this.salary = salary;
		this.department = department;
		this.designation = designation;
	}

	public Employee(int Emp_id, String name, int salary, String department, String designation) {
		this.Emp_id = Emp_id;
		this.name = name;
		this.salary = salary;
		this.department = department;
		this.designation = designation;
	}
	
	
}

