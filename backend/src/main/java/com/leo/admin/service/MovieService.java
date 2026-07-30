package com.leo.admin.service;

import com.leo.admin.common.PageData;
import com.leo.admin.dto.movie.MovieCreateRequest;
import com.leo.admin.dto.movie.MovieOut;
import com.leo.admin.dto.movie.MovieUpdateRequest;
import com.leo.admin.entity.Movie;
import com.leo.admin.exception.NotFoundException;
import com.leo.admin.repository.MovieRepository;
import javax.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MovieService {

    private final MovieRepository movieRepository;

    @Transactional(readOnly = true)
    public MovieOut getMovie(Integer movieId) {
        return toOut(findMovie(movieId));
    }

    @Transactional(readOnly = true)
    public PageData<MovieOut> listMovies(String keyword, String genre, Boolean isActive, int page, int pageSize) {
        Specification<Movie> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.trim().isEmpty()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                        cb.like(root.get("title"), like),
                        cb.like(root.get("director"), like),
                        cb.like(root.get("description"), like)
                ));
            }
            if (genre != null && !genre.trim().isEmpty()) {
                predicates.add(cb.equal(root.get("genre"), genre));
            }
            if (isActive != null) {
                predicates.add(cb.equal(root.get("isActive"), isActive));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<Movie> result = movieRepository.findAll(
                spec,
                PageRequest.of(page - 1, pageSize, Sort.by(Sort.Direction.DESC, "id"))
        );
        List<MovieOut> items = result.getContent().stream().map(this::toOut).collect(java.util.stream.Collectors.toList());
        return new PageData<>(items, result.getTotalElements(), page, pageSize);
    }

    @Transactional
    public MovieOut createMovie(MovieCreateRequest request) {
        Movie movie = new Movie();
        movie.setTitle(request.getTitle());
        movie.setDirector(request.getDirector());
        movie.setGenre(request.getGenre());
        movie.setReleaseYear(request.getReleaseYear());
        movie.setDurationMinutes(request.getDurationMinutes());
        movie.setRating(request.getRating());
        movie.setDescription(request.getDescription());
        movie.setIsActive(request.getIsActive() == null || request.getIsActive());
        return toOut(movieRepository.save(movie));
    }

    @Transactional
    public MovieOut updateMovie(Integer movieId, MovieUpdateRequest request) {
        Movie movie = findMovie(movieId);
        if (request.getTitle() != null) {
            movie.setTitle(request.getTitle());
        }
        if (request.getDirector() != null) {
            movie.setDirector(request.getDirector());
        }
        if (request.getGenre() != null) {
            movie.setGenre(request.getGenre());
        }
        if (request.getReleaseYear() != null) {
            movie.setReleaseYear(request.getReleaseYear());
        }
        if (request.getDurationMinutes() != null) {
            movie.setDurationMinutes(request.getDurationMinutes());
        }
        if (request.getRating() != null) {
            movie.setRating(request.getRating());
        }
        if (request.getDescription() != null) {
            movie.setDescription(request.getDescription());
        }
        if (request.getIsActive() != null) {
            movie.setIsActive(request.getIsActive());
        }
        return toOut(movieRepository.save(movie));
    }

    @Transactional
    public void deleteMovie(Integer movieId) {
        Movie movie = findMovie(movieId);
        movieRepository.delete(movie);
    }

    private Movie findMovie(Integer movieId) {
        return movieRepository.findById(movieId)
                .orElseThrow(() -> new NotFoundException("Movie not found"));
    }

    private MovieOut toOut(Movie movie) {
        return MovieOut.builder()
                .id(movie.getId())
                .title(movie.getTitle())
                .director(movie.getDirector())
                .genre(movie.getGenre())
                .releaseYear(movie.getReleaseYear())
                .durationMinutes(movie.getDurationMinutes())
                .rating(movie.getRating())
                .description(movie.getDescription())
                .isActive(movie.getIsActive())
                .createdAt(movie.getCreatedAt())
                .updatedAt(movie.getUpdatedAt())
                .build();
    }
}
