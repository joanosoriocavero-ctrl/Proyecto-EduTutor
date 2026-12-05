package edu.upc.sistemas.edututor.tracking.interfaces.rest.resources;

import java.util.List;

/**
 * Página de resultados: "page" empieza en 0.
 */
public record PaginaResource<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
}
