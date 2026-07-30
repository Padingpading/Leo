package com.leo.admin.controller;

import com.leo.admin.common.ApiResponse;
import com.leo.admin.common.PageData;
import com.leo.admin.dto.movie.MovieCreateRequest;
import com.leo.admin.dto.movie.MovieOut;
import com.leo.admin.dto.movie.MovieUpdateRequest;
import com.leo.admin.security.RequirePermission;
import com.leo.admin.service.MovieService;
import javax.validation.Valid;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequestMapping("/api/v1/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;

    @GetMapping
    @RequirePermission("movie:list")
    public ApiResponse<PageData<MovieOut>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String genre,
            @RequestParam(value = "is_active", required = false) Boolean isActive,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(value = "page_size", defaultValue = "10") @Min(1) @Max(100) int pageSize
    ) {
        return ApiResponse.ok(movieService.listMovies(keyword, genre, isActive, page, pageSize));
    }

    @GetMapping("/{movieId}")
    @RequirePermission("movie:read")
    public ApiResponse<MovieOut> get(@PathVariable Integer movieId) {
        return ApiResponse.ok(movieService.getMovie(movieId));
    }

    @PostMapping
    @RequirePermission("movie:create")
    public ApiResponse<MovieOut> create(@Valid @RequestBody MovieCreateRequest request) {
        return ApiResponse.ok(movieService.createMovie(request), "Movie created");
    }

    @PutMapping("/{movieId}")
    @RequirePermission("movie:update")
    public ApiResponse<MovieOut> update(
            @PathVariable Integer movieId,
            @Valid @RequestBody MovieUpdateRequest request
    ) {
        return ApiResponse.ok(movieService.updateMovie(movieId, request), "Movie updated");
    }

    @DeleteMapping("/{movieId}")
    @RequirePermission("movie:delete")
    public ApiResponse<Void> delete(@PathVariable Integer movieId) {
        movieService.deleteMovie(movieId);
        return ApiResponse.ok(null, "Movie deleted");
    }
}
