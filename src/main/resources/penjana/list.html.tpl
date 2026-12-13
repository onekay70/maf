<!DOCTYPE html>
<html th:replace="~{layout/main :: layout(~{::title}, ~{::section})}" xmlns:th="http://www.thymeleaf.org">
<head><title>@@LABEL@@</title></head>
<body>
<section>
  <div class="d-flex justify-content-between align-items-center mb-3">
    <h3 class="mb-0">@@LABEL@@</h3>
    <a th:href="@{${base} + '/new'}" class="btn btn-primary"><i class="bi bi-plus-lg"></i> Tambah</a>
  </div>
  <div class="card">
    <div class="card-header"><div th:replace="~{fragments/common :: search(${base}, ${q})}"></div></div>
    <div class="card-body p-0 table-responsive">
      <table class="table table-striped table-hover table-sm mb-0 align-middle">
        <thead>
          <tr>
            <th class="d-none d-md-table-cell">ID</th>
@@LIST_HEAD@@            <th:block th:replace="~{fragments/common :: auditHead}"></th:block>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr th:each="e : ${page.content}">
            <td class="d-none d-md-table-cell" th:text="${e.id}"></td>
@@LIST_CELLS@@            <th:block th:replace="~{fragments/common :: auditCells(${e})}"></th:block>
            <td th:replace="~{fragments/common :: actions(${base}, ${e.id})}"></td>
          </tr>
          <tr th:if="${page.empty}"><td colspan="@@LIST_COLSPAN@@" class="text-center text-muted py-4">Tiada rekod.</td></tr>
        </tbody>
      </table>
    </div>
    <div class="card-footer"><div th:replace="~{fragments/common :: pager(${page}, ${base}, ${q})}"></div></div>
  </div>
</section>
</body>
</html>
