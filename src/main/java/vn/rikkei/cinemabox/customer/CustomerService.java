package vn.rikkei.cinemabox.customer;

import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.cinemabox.common.BadRequestException;
import vn.rikkei.cinemabox.common.ConflictException;
import vn.rikkei.cinemabox.common.PageResponse;
import vn.rikkei.cinemabox.common.ResourceNotFoundException;

@Service
@Transactional(readOnly = true)
public class CustomerService {

    private static final Set<String> LEVELS = Set.of("STANDARD", "GOLD");

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional
    public CustomerResponse create(CustomerCreateRequest req) {
        String email = req.email().trim();
        if (customerRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email đã tồn tại: " + email);
        }

        Customer c = new Customer();
        c.setFullName(req.fullName().trim());
        c.setEmail(email);
        c.setPhone(req.phone());
        c.setMemberLevel(req.memberLevel());   // null -> @PrePersist đặt STANDARD
        Customer saved = customerRepository.saveAndFlush(c);
        return CustomerResponse.from(saved);
    }

    public CustomerResponse getById(Long id) {
        return customerRepository.findById(id)
                .map(CustomerResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khách hàng id=" + id));
    }

    /** page từ 0; size 1..25; memberLevel null = lấy tất cả. Sắp xếp theo id tăng dần. */
    public PageResponse<CustomerResponse> list(int page, int size, String memberLevel) {
        if (page < 0) {
            throw new BadRequestException("page phải >= 0");
        }
        if (size < 1 || size > 25) {
            throw new BadRequestException("size phải từ 1 đến 25");
        }
        if (memberLevel != null && !LEVELS.contains(memberLevel)) {
            throw new BadRequestException("memberLevel chỉ nhận STANDARD hoặc GOLD");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        Page<Customer> result = memberLevel == null
                ? customerRepository.findAll(pageable)
                : customerRepository.findByMemberLevel(memberLevel, pageable);
        return PageResponse.from(result.map(CustomerResponse::from));
    }
}
