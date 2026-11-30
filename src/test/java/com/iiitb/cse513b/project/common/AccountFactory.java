package com.iiitb.cse513b.project.common;

import org.springframework.stereotype.Component;

import com.iiitb.cse513b.project.admin.Admin;
import com.iiitb.cse513b.project.admin.AdminRepository;
import com.iiitb.cse513b.project.security.Role;
import com.iiitb.cse513b.project.student.Student;
import com.iiitb.cse513b.project.student.StudentRepository;
import com.iiitb.cse513b.project.user.User;
import com.iiitb.cse513b.project.user.UserRepository;

/** Creates users with the matching student or admin profile for tests. */
@Component
public class AccountFactory {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AdminRepository adminRepository;

    public AccountFactory(
        UserRepository userRepository,
        StudentRepository studentRepository,
        AdminRepository adminRepository
    ) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.adminRepository = adminRepository;
    }

    public Student student(String rollNumber, String firstName, String lastName, String email) {
        User user = new User(email, firstName, lastName, Role.STUDENT);
        user.addStudentProfile(rollNumber);
        return userRepository.save(user).getStudent();
    }

    public User admin(String firstName, String lastName, String email) {
        User user = new User(email, firstName, lastName, Role.ADMIN);
        user.addAdminProfile();
        return userRepository.save(user);
    }
}
