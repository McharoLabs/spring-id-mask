package tz.co.vodacom.mpesa.b2c.lib.idmask.support;

import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.Mask;
import tz.co.vodacom.mpesa.b2c.lib.idmask.annotation.UnMask;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

    public record UserResponse(@Mask Long id, @Mask Long managerId, String name) { }

    public record TransferRequest(@UnMask(message = "Invalid account id") Long accountId, long amount) { }

    public record TransferResponse(@Mask Long accountId, long amount) { }

    public record Search(@UnMask(message = "Invalid team id") Long teamId) { }

    /** JavaBean-style query object, bound through setters rather than a constructor. */
    public static class Filter {
        @UnMask(message = "Invalid owner id")
        private Long ownerId;
        private Long page;

        public Long getOwnerId() {
            return ownerId;
        }

        public void setOwnerId(Long ownerId) {
            this.ownerId = ownerId;
        }

        public Long getPage() {
            return page;
        }

        public void setPage(Long page) {
            this.page = page;
        }
    }

    @GetMapping("/projects")
    public List<Long> projects(Filter filter) {
        return List.of(filter.getOwnerId(), filter.getPage());
    }

    @GetMapping("/users/{id}")
    public UserResponse get(@PathVariable @UnMask(message = "Invalid user id") Long id) {
        return new UserResponse(id, id + 1, "user-" + id);
    }

    @GetMapping("/users/{id}/int")
    public int getInt(@PathVariable @UnMask int id) {
        return id;
    }

    @GetMapping("/users/plain/{id}")
    public long plain(@PathVariable Long id) {
        return id;
    }

    @GetMapping("/users")
    public List<Long> list(@RequestParam(required = false) @UnMask(message = "Invalid manager id") Long managerId,
                           @RequestParam(required = false) @UnMask(message = "Invalid ids") List<Long> ids) {
        return managerId != null ? List.of(managerId) : (ids != null ? ids : List.of());
    }

    @GetMapping("/optional")
    public String optional(@RequestParam @UnMask java.util.Optional<Long> id,
                           @RequestParam(required = false) @UnMask Long[] more) {
        return id.map(String::valueOf).orElse("none") + "|" + (more == null ? "" : java.util.Arrays.toString(more));
    }

    @GetMapping("/teams")
    public Long search(@ModelAttribute Search search) {
        return search.teamId();
    }

    @PostMapping("/transfers")
    public TransferResponse transfer(@RequestBody TransferRequest request) {
        return new TransferResponse(request.accountId(), request.amount());
    }
}
