package uz.dmbroker.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Entity
@Table(name = "courses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_name", length = 3000)
    private String courseName;

    @Column(name = "course_index", length = 10)
    private String courseIndex;

    @Column(name = "total", length = 5)
    private Integer total;

    @Column(name = "practical", length = 5)
    private Integer practical;

    @Column(name = "lecture", length = 5)
    private Integer lecture;

    @Column(name = "bob_id", length = 10)
    private String bobId;

} 