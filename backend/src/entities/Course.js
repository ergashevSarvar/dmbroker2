import { Entity, PrimaryGeneratedColumn, Column } from 'typeorm';

@Entity('courses')
export class Course {
    @PrimaryGeneratedColumn()
    id;

    @Column({ type: 'varchar', length: 3000 })
    course_name;
} 