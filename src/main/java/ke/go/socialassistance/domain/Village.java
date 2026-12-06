package ke.go.socialassistance.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "villages", uniqueConstraints = @UniqueConstraint(columnNames = {"sub_location_id", "name"}))
public class Village {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sub_location_id", nullable = false)
    private SubLocation subLocation;
    @Column(nullable = false, length = 100)
    private String name;

    protected Village() {
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public SubLocation getSubLocation() {
        return subLocation;
    }
}
