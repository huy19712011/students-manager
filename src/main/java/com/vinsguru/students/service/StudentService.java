package com.vinsguru.students.service;

import com.vinsguru.students.dto.StudentRequest;
import com.vinsguru.students.dto.StudentResponse;
import com.vinsguru.students.entity.Student;
import com.vinsguru.students.exceptions.StudentNotFoundException;
import com.vinsguru.students.mapper.StudentMapper;
import com.vinsguru.students.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository repository;

    public StudentService(StudentRepository repository) {
        this.repository = repository;
    }

    public List<StudentResponse> findAll() {
        return repository.findAll(Sort.by("id"))
                         .stream()
                         .map(StudentMapper::toResponse)
                         .toList();
    }

    public StudentResponse findById(Long id) {
        return StudentMapper.toResponse(getStudent(id));
    }

    @Transactional
    public StudentResponse create(StudentRequest request) {
        var saved = repository.save(StudentMapper.toEntity(request));
        return StudentMapper.toResponse(saved);
    }

    @Transactional
    public StudentResponse update(Long id, StudentRequest request) {
        var student = getStudent(id);
        StudentMapper.updateEntity(student, request);
        return StudentMapper.toResponse(repository.save(student));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getStudent(id));
    }

    private Student getStudent(Long id) {
        return repository.findById(id)
                         .orElseThrow(() -> new StudentNotFoundException(id));
    }

}
