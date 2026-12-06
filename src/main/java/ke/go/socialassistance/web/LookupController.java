package ke.go.socialassistance.web;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/lookups")
public class LookupController {
    private final JdbcTemplate jdbc;

    public LookupController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/counties")
    public List<Map<String, Object>> counties() {
        return jdbc.queryForList("SELECT id,name FROM counties ORDER BY name");
    }

    @GetMapping("/sub-counties")
    public List<Map<String, Object>> subCounties(@RequestParam int countyId) {
        return jdbc.queryForList("SELECT id,name FROM sub_counties WHERE county_id=? ORDER BY name", countyId);
    }

    @GetMapping("/locations")
    public List<Map<String, Object>> locations(@RequestParam int subCountyId) {
        return jdbc.queryForList("SELECT id,name FROM locations WHERE sub_county_id=? ORDER BY name", subCountyId);
    }

    @GetMapping("/sub-locations")
    public List<Map<String, Object>> subLocations(@RequestParam int locationId) {
        return jdbc.queryForList("SELECT id,name FROM sub_locations WHERE location_id=? ORDER BY name", locationId);
    }

    @GetMapping("/villages")
    public List<Map<String, Object>> villages(@RequestParam int subLocationId) {
        return jdbc.queryForList("SELECT id,name FROM villages WHERE sub_location_id=? ORDER BY name", subLocationId);
    }

    @GetMapping("/villages/{villageId}/path")
    public Map<String, Object> villagePath(@PathVariable int villageId) {
        return jdbc.queryForMap("SELECT c.id countyId, sc.id subCountyId, l.id locationId, sl.id subLocationId, v.id villageId FROM villages v JOIN sub_locations sl ON sl.id=v.sub_location_id JOIN locations l ON l.id=sl.location_id JOIN sub_counties sc ON sc.id=l.sub_county_id JOIN counties c ON c.id=sc.county_id WHERE v.id=?", villageId);
    }

    @GetMapping("/programmes")
    public List<Map<String, Object>> programmes() {
        return jdbc.queryForList("SELECT id,code,name FROM programmes WHERE active=TRUE ORDER BY name");
    }

    @GetMapping("/sexes")
    public List<Map<String, Object>> sexes() {
        return jdbc.queryForList("SELECT code,label FROM sexes WHERE active=TRUE ORDER BY label");
    }

    @GetMapping("/marital-statuses")
    public List<Map<String, Object>> maritalStatuses() {
        return jdbc.queryForList("SELECT code,label FROM marital_statuses WHERE active=TRUE ORDER BY label");
    }
}
