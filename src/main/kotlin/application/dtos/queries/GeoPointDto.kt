// SEG3102 Project. Mark Chen, 300354734

package application.dtos.queries

/** D3 bonus (hiking map): a WGS 84 position, in decimal degrees. Used as input and in results. */
data class GeoPointDto(val latitude: Double, val longitude: Double)
