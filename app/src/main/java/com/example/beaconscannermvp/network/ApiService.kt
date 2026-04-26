package com.example.beaconscannermvp.network

import com.example.beaconscannermvp.network.dto.BeaconMessageDto
import com.example.beaconscannermvp.network.dto.BuildingDto
import retrofit2.http.GET
import retrofit2.http.Path

interface ApiService {
    @GET("public/navigation/buildings/{code}/")
    suspend fun getBuilding(@Path("code") code: String): BuildingDto

    @GET("mobile/beacons/{beaconCode}/messages/")
    suspend fun getBeaconMessages(@Path("beaconCode") beaconCode: String): List<BeaconMessageDto>
}
