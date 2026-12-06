package ke.go.socialassistance.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "locations", uniqueConstraints = @UniqueConstraint(columnNames = {"sub_county_id", "name"}))
public class Location {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "sub_county_id", nullable = false)
    private SubCounty subCounty;
    @Column(nullable = false, length = 100)
    private String name;

    protected Location() {
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public SubCounty getSubCounty() {
        return subCounty;
    }
}
