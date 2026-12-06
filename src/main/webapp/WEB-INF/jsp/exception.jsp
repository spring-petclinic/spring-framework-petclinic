<%@ page session="false" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="spring" uri="http://www.springframework.org/tags" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="petclinic" tagdir="/WEB-INF/tags" %>

<petclinic:layout pageName="error">

    <spring:url value="/resources/images/pets.png" var="petsImage"/>
    <img src="${petsImage}" alt="A cat and a dog"/>

    <h2>Something happened...</h2>

    <p><c:out value="${problem.status}"/> - <c:out value="${problem.title}"/></p>
    <c:if test="${not empty problem.detail}">
        <p><c:out value="${problem.detail}"/></p>
    </c:if>

</petclinic:layout>
