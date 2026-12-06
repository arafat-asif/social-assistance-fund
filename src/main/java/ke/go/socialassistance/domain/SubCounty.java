package ke.go.socialassistance.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "sub_counties", uniqueConstraints = @UniqueConstraint(columnNames = {"county_id", "name"}))
public class SubCounty {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "county_id", nullable = false)
    private County county;
    @Column(nullable = false, length = 100)
    private String name;

    protected SubCounty() {
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public County getCounty() {
        return county;
    }
}
