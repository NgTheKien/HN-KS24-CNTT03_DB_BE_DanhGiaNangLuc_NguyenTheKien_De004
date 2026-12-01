package vn.rikkei.cinemabox.common;

/** Tham số sai kiểu hoặc ngoài phạm vi (page âm, size > 25, memberLevel lạ). Chuyển thành 400 BAD_REQUEST. */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
