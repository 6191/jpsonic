<script src="<c:url value='/dwr/engine.js'/>"></script>
<script>
    dwr.engine.setHeaders({
        "${_csrf.headerName}": "${_csrf.token}"
    });
</script>
