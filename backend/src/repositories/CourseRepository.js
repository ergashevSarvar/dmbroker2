import { Repository } from 'typeorm';
import { Course } from '../entities/Course.js';

export class CourseRepository {
    constructor(repository) {
        this.repository = repository;
    }

    async create(courseName) {
        const course = this.repository.create({ course_name: courseName });
        return await this.repository.save(course);
    }

    async findAll() {
        return await this.repository.find();
    }

    async findById(id) {
        return await this.repository.findOneBy({ id });
    }

    async update(id, courseName) {
        await this.repository.update(id, { course_name: courseName });
        return await this.findById(id);
    }

    async delete(id) {
        const result = await this.repository.delete(id);
        return result.affected > 0;
    }
} 