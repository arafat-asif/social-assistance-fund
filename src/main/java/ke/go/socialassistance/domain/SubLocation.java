package ke.go.socialassistance.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "sub_locations", uniqueConstraints = @UniqueConstraint(columnNames = {"location_id", "name"}))
public class SubLocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;
    @Column(nullable = false, length = 100)
    private String name;

    protected SubLocation() {
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Location getLocation() {
        return location;
    }
}
