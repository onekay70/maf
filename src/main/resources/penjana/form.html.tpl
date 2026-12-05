<!DOCTYPE html>
<html th:replace="~{layout/main :: layout(~{::title}, ~{::section})}" xmlns:th="http://www.thymeleaf.org">
<head><title th:text="${form.id == null} ? 'Tambah @@LABEL@@' : 'Edit @@LABEL@@'">Borang</title></head>
<body>
<section>
  <h3 class="mb-3" th:text="${form.id == null} ? 'Tambah @@LABEL@@' : 'Edit @@LABEL@@'">Borang</h3>
  <div class="card">
    <form th:action="@{${base}}" th:object="${form}" method="post" novalidate>
      <div class="card-body">
        <input type="hidden" th:field="*{id}">
@@FORM_INPUTS@@      </div>
      <div class="card-footer">
        <button type="submit" class="btn btn-primary">Simpan</button>
        <a th:href="@{${base}}" class="btn btn-secondary">Batal</a>
      </div>
    </form>
  </div>
</section>
</body>
</html>
