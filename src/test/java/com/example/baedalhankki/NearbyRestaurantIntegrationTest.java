package com.example.baedalhankki;

import com.example.baedalhankki.global.exception.ApiException;
import com.example.baedalhankki.global.exception.ErrorCode;
import com.example.baedalhankki.global.security.AuthMember;
import com.example.baedalhankki.location.client.AddressGeocoder;
import com.example.baedalhankki.location.client.GeocodedAddress;
import com.example.baedalhankki.location.dto.DeliveryAddressRequestDto;
import com.example.baedalhankki.location.entity.GeoPoint;
import com.example.baedalhankki.location.facade.LocationFacade;
import com.example.baedalhankki.location.service.LocationService;
import com.example.baedalhankki.member.entity.Member;
import com.example.baedalhankki.member.entity.MemberRole;
import com.example.baedalhankki.member.repository.MemberRepository;
import com.example.baedalhankki.restaurant.entity.Restaurant;
import com.example.baedalhankki.restaurant.repository.RestaurantRepository;
import com.example.baedalhankki.restaurant.facade.NearbyRestaurantFacade;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:nearby-test;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class NearbyRestaurantIntegrationTest {
    @MockitoBean
    private AddressGeocoder geocoder;

    private final MemberRepository members;
    private final RestaurantRepository restaurants;
    private final LocationFacade locations;
    private final LocationService locationService;
    private final NearbyRestaurantFacade nearby;
    private final MockMvc mvc;
    private final ObjectMapper json;
    private final List<Long> memberIds = new ArrayList<>();
    private final List<Long> restaurantIds = new ArrayList<>();
    private GeoPoint center;
    private Member customer;

    @Autowired
    NearbyRestaurantIntegrationTest(MemberRepository members, RestaurantRepository restaurants,
            LocationFacade locations, LocationService locationService, NearbyRestaurantFacade nearby,
            MockMvc mvc, ObjectMapper json) {
        this.members = members;
        this.restaurants = restaurants;
        this.locations = locations;
        this.locationService = locationService;
        this.nearby = nearby;
        this.mvc = mvc;
        this.json = json;
    }

    @BeforeEach
    void setUp() {
        center = new GeoPoint(37.5, 127);
        customer = member(MemberRole.CUSTOMER);
        when(geocoder.geocode(anyString())).thenAnswer(invocation -> {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
            return new GeocodedAddress(invocation.getArgument(0), center);
        });
        locations.changeDeliveryAddress(customer.getId(), new DeliveryAddressRequestDto("테스트 도로 1", "101호"));
        clearInvocations(geocoder);
    }

    @AfterEach
    void cleanUp() {
        restaurants.deleteAllById(restaurantIds);
        members.deleteAllById(memberIds);
    }

    @Test
    void 저장한_주소의_기본_5km_범위만_거리순으로_조회한다() {
        var far = store("먼 가게", north(6000));
        var middle = store("중간 가게", north(3000));
        var same = store("같은 위치", center);
        var close = store("가까운 가게", north(1000));
        store("위치 미등록", null);
        var response = nearby.search(customer.getId(), null, 0, 20);
        assertEquals(5, response.radiusKm());
        assertEquals(List.of(same.getId(), close.getId(), middle.getId()),
                response.restaurants().stream().map(restaurant -> restaurant.restaurantId()).toList());
        assertEquals(0, response.restaurants().getFirst().distanceMeters());
        assertEquals(1000, response.restaurants().get(1).distanceMeters());
        assertFalse(response.hasNext());
        assertTrue(response.restaurants().stream().noneMatch(restaurant -> restaurant.restaurantId().equals(far.getId())));
    }

    @Test
    void 반경_경계는_포함하고_경계_밖은_제외한다() {
        var edge = store("경계", north(5000));
        store("경계 밖", north(5000.01));
        var response = nearby.search(customer.getId(), 5.0, 0, 20);
        assertEquals(List.of(edge.getId()), response.restaurants().stream().map(restaurant -> restaurant.restaurantId()).toList());
        assertEquals(5000, response.restaurants().getFirst().distanceMeters());
    }

    @Test
    void 반경을_선택하고_페이지를_나눠서_조회한다() {
        var first = store("첫 가게", north(1000));
        var second = store("둘째 가게", north(2000));
        store("셋째 가게", north(4000));
        var page0 = nearby.search(customer.getId(), 3.0, 0, 1);
        var page1 = nearby.search(customer.getId(), 3.0, 1, 1);
        assertEquals(first.getId(), page0.restaurants().getFirst().restaurantId());
        assertTrue(page0.hasNext());
        assertEquals(second.getId(), page1.restaurants().getFirst().restaurantId());
        assertFalse(page1.hasNext());
    }

    @Test
    void 같은_거리의_가게도_식별자_순으로_안정적으로_조회한다() {
        var first = store("A", center);
        var second = store("B", center);
        assertEquals(first.getId(), nearby.search(customer.getId(), null, 0, 1).restaurants().getFirst().restaurantId());
        assertEquals(second.getId(), nearby.search(customer.getId(), null, 1, 1).restaurants().getFirst().restaurantId());
    }

    @Test
    void 주소를_바꾸면_검색_중심도_바뀐다() {
        store("이전 주소 가게", center);
        center = new GeoPoint(35.1, 129.0);
        var moved = store("새 주소 가게", center);
        locations.changeDeliveryAddress(customer.getId(), new DeliveryAddressRequestDto("다른 도로 2", "202호"));
        assertEquals(List.of(moved.getId()), nearby.search(customer.getId(), null, 0, 20).restaurants().stream()
                .map(restaurant -> restaurant.restaurantId()).toList());
        assertEquals("다른 도로 2", locationService.getDeliveryAddress(customer.getId()).address());
    }

    @Test
    void 주소_변환에_실패하면_기존_주소를_보존한다() {
        doThrow(new ApiException(ErrorCode.ADDRESS_LOOKUP_UNAVAILABLE)).when(geocoder).geocode(anyString());
        assertThrows(ApiException.class, () -> locations.changeDeliveryAddress(customer.getId(),
                new DeliveryAddressRequestDto("변경 실패 주소", "202호")));
        assertEquals("테스트 도로 1", locationService.getDeliveryAddress(customer.getId()).address());
        assertEquals(center, locationService.getDeliveryLocation(customer.getId()));
    }

    @Test
    void 주소가_없으면_전체_가게를_대신_반환하지_않는다() throws Exception {
        var unset = member(MemberRole.CUSTOMER);
        store("가게", center);
        mvc.perform(get("/api/restaurants").session(session(unset)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DELIVERY_ADDRESS_REQUIRED"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "20.1", "NaN", "Infinity", "abc"})
    void 잘못된_반경을_거절한다(String radius) throws Exception {
        mvc.perform(get("/api/restaurants").session(session(customer)).param("radiusKm", radius))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 잘못된_페이지와_주소_요청을_거절한다() throws Exception {
        mvc.perform(get("/api/restaurants").session(session(customer)).param("page", "-1"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/restaurants").session(session(customer)).param("size", "101"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/members/me/delivery-address").session(session(customer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"address\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/members/me/delivery-address").session(session(customer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"address\":\"주소\",\"memberId\":999}"))
                .andExpect(status().isBadRequest());
        verify(geocoder, never()).geocode(anyString());
    }

    @Test
    void 미인증과_다른_역할의_주소_수정을_차단한다() throws Exception {
        mvc.perform(get("/api/restaurants")).andExpect(status().isUnauthorized());
        var owner = member(MemberRole.OWNER);
        mvc.perform(put("/api/members/me/delivery-address").session(session(owner))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"address\":\"다른 주소\"}"))
                .andExpect(status().isForbidden());
        verify(geocoder, never()).geocode(anyString());
    }

    @Test
    void 주소_API는_상세_주소를_좌표_변환사로_보내지_않는다() throws Exception {
        mvc.perform(put("/api/members/me/delivery-address").session(session(customer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(new DeliveryAddressRequestDto("새 도로 10", "비공개 502호"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.addressDetail").value("비공개 502호"))
                .andExpect(jsonPath("$.latitude").doesNotExist());
        verify(geocoder).geocode("새 도로 10");
        mvc.perform(get("/api/members/me/delivery-address").session(session(customer)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.address").value("새 도로 10"));
    }

    @Test
    void 가게_위치는_소유자나_운영자만_수정한다() throws Exception {
        var restaurant = store("가게", null);
        var owner = members.findById(restaurant.getOwnerId()).orElseThrow();
        mvc.perform(put("/api/owner/restaurant/location").session(session(owner))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"address\":\"가게 도로 1\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.restaurantId").value(restaurant.getId()));
        assertEquals(center.latitude(), restaurants.findById(restaurant.getId()).orElseThrow().getLatitude());
        mvc.perform(put("/api/admin/restaurants/{id}/location", restaurant.getId()).session(session(customer))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"address\":\"변경 주소\"}"))
                .andExpect(status().isForbidden());
        var anotherOwner = member(MemberRole.OWNER);
        mvc.perform(put("/api/owner/restaurant/location").session(session(anotherOwner))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"address\":\"변경 주소\"}"))
                .andExpect(status().isNotFound());
        var admin = member(MemberRole.ADMIN);
        mvc.perform(put("/api/admin/restaurants/{id}/location", restaurant.getId()).session(session(admin))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"address\":\"운영자 수정 주소\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void 날짜_변경선을_넘는_가게도_가까우면_포함한다() {
        center = new GeoPoint(0, 179.999);
        locations.changeDeliveryAddress(customer.getId(), new DeliveryAddressRequestDto("경계 테스트 주소", ""));
        var close = store("날짜 변경선 건너", new GeoPoint(0, -179.999));
        var response = nearby.search(customer.getId(), 1.0, 0, 20);
        assertEquals(close.getId(), response.restaurants().getFirst().restaurantId());
        assertTrue(response.restaurants().getFirst().distanceMeters() < 250);
    }

    @Test
    void 극지방에서는_모든_경도를_대상으로_거리를_판단한다() {
        center = new GeoPoint(90, 0);
        locations.changeDeliveryAddress(customer.getId(), new DeliveryAddressRequestDto("극지방 테스트 주소", ""));
        var close = store("극점 인근", new GeoPoint(89.99, 170));
        assertEquals(close.getId(), nearby.search(customer.getId(), 2.0, 0, 20).restaurants().getFirst().restaurantId());
    }

    private Member member(MemberRole role) {
        Member member = members.save(Member.create(UUID.randomUUID().toString(), "unused", "테스트 회원", role));
        memberIds.add(member.getId());
        return member;
    }

    private Restaurant store(String name, GeoPoint point) {
        Restaurant restaurant = Restaurant.create(name, 3000, member(MemberRole.OWNER));
        if (point != null) {
            restaurant.changeLocation(name + " 주소", point);
        }
        restaurant = restaurants.save(restaurant);
        restaurantIds.add(restaurant.getId());
        return restaurant;
    }

    private GeoPoint north(double meters) {
        return new GeoPoint(center.latitude() + Math.toDegrees(meters / (GeoPoint.EARTH_RADIUS_KM * 1000)), center.longitude());
    }

    private MockHttpSession session(Member member) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                new AuthMember(member.getId(), member.getRole()), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + member.getRole().name()))));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }
}
