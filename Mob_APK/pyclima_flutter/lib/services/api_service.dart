import 'package:dio/dio.dart';
import 'package:file_picker/file_picker.dart';

import '../models/app_models.dart';

class ApiService {
  ApiService({required String baseUrl})
    : _dio = Dio(
        BaseOptions(
          baseUrl:
              baseUrl.endsWith('/')
                  ? baseUrl.substring(0, baseUrl.length - 1)
                  : baseUrl,
          connectTimeout: const Duration(seconds: 20),
          receiveTimeout: const Duration(minutes: 2),
          sendTimeout: const Duration(minutes: 2),
        ),
      );

  final Dio _dio;

  Future<bool> healthCheck() async {
    try {
      await _dio.get('/health');
      return true;
    } catch (_) {
      return false;
    }
  }

  Future<UploadPayload> uploadFiles(List<PlatformFile> files) async {
    final formData = FormData();
    for (final file in files) {
      if (file.path != null) {
        formData.files.add(
          MapEntry(
            'files',
            await MultipartFile.fromFile(file.path!, filename: file.name),
          ),
        );
      } else if (file.bytes != null) {
        formData.files.add(
          MapEntry(
            'files',
            MultipartFile.fromBytes(file.bytes!, filename: file.name),
          ),
        );
      }
    }
    try {
      final response = await _dio.post<Map<String, dynamic>>(
        '/upload',
        data: formData,
      );
      return UploadPayload.fromJson(response.data ?? const <String, dynamic>{});
    } on DioException catch (error) {
      throw Exception(_messageFor(error));
    }
  }

  Future<void> deleteSession(String sessionId) async {
    try {
      await _dio.delete('/session/$sessionId');
    } on DioException catch (error) {
      throw Exception(_messageFor(error));
    }
  }

  Future<HeatmapData> fetchHeatmap({
    required String sessionId,
    required String filename,
    required String variable,
    required int timeIndex,
    required int timeStartIdx,
    required int timeEndIdx,
  }) async {
    final response = await _post(
      '/heatmap',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'time_index': timeIndex,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
      },
    );
    return HeatmapData.fromJson(response);
  }

  Future<TimeSeriesData> fetchTimeSeries({
    required String sessionId,
    required String filename,
    required String variable,
    required String aggregation,
    required int rollingWindow,
    required double anomalyThreshold,
    required int timeStartIdx,
    required int timeEndIdx,
    double? lat,
    double? lon,
  }) async {
    final response = await _post(
      '/timeseries',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'aggregation': aggregation,
        'rolling_window': rollingWindow,
        'anomaly_threshold': anomalyThreshold,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
        if (lat != null) 'lat': lat,
        if (lon != null) 'lon': lon,
      },
    );
    return TimeSeriesData.fromJson(response);
  }

  Future<EventsData> fetchEvents({
    required String sessionId,
    required String filename,
    required String variable,
    required double anomalyThreshold,
    required int spellLength,
    required int timeStartIdx,
    required int timeEndIdx,
  }) async {
    final response = await _post(
      '/ml_events',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'anomaly_threshold': anomalyThreshold,
        'spell_length': spellLength,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
      },
    );
    return EventsData.fromJson(response);
  }

  Future<InsightData> fetchInsight({
    required String sessionId,
    required String filename,
    required String variable,
    required int timeStartIdx,
    required int timeEndIdx,
  }) async {
    final response = await _post(
      '/ml_insight',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
      },
    );
    return InsightData.fromJson(response);
  }

  Future<ModelsData> fetchModels({
    required String sessionId,
    required String filename,
    required String variable,
    required int forecastSteps,
    required int timeStartIdx,
    required int timeEndIdx,
  }) async {
    final response = await _post(
      '/ml_models',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'forecast_steps': forecastSteps,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
      },
    );
    return ModelsData.fromJson(response);
  }

  Future<CompareData> compareDatasets({
    required String sessionId,
    required String variable,
    required String filenameA,
    required String filenameB,
    required int timeStartIdx,
    required int timeEndIdx,
  }) async {
    final response = await _post(
      '/compare',
      data: <String, dynamic>{
        'session_id': sessionId,
        'variable': variable,
        'filename_a': filenameA,
        'filename_b': filenameB,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
      },
    );
    return CompareData.fromJson(response);
  }

  Future<CompareData> compareTimesteps({
    required String sessionId,
    required String filename,
    required String variable,
    required int timeIndexA,
    required int timeIndexB,
  }) async {
    final response = await _post(
      '/compare',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'time_index_a': timeIndexA,
        'time_index_b': timeIndexB,
      },
    );
    return CompareData.fromJson(response);
  }

  Future<StoryData> fetchStory({
    required String sessionId,
    required String filename,
    required String variable,
    required double anomalyThreshold,
    required int timeStartIdx,
    required int timeEndIdx,
  }) async {
    final response = await _post(
      '/story',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'anomaly_threshold': anomalyThreshold,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
      },
    );
    return StoryData.fromJson(response);
  }

  Future<GlobeData> fetchGlobe({
    required String sessionId,
    required String filename,
    required String variable,
    required int timeIndex,
    required int pointCap,
    required int terrainMaxPts,
    required int timeStartIdx,
    required int timeEndIdx,
  }) async {
    final response = await _post(
      '/globe',
      data: <String, dynamic>{
        'session_id': sessionId,
        'filename': filename,
        'variable': variable,
        'time_index': timeIndex,
        'point_cap': pointCap,
        'terrain_max_pts': terrainMaxPts,
        'time_start_idx': timeStartIdx,
        'time_end_idx': timeEndIdx,
      },
    );
    return GlobeData.fromJson(response);
  }

  Future<Map<String, dynamic>> _post(
    String path, {
    required Map<String, dynamic> data,
  }) async {
    try {
      final response = await _dio.post<Map<String, dynamic>>(path, data: data);
      return response.data ?? const <String, dynamic>{};
    } on DioException catch (error) {
      throw Exception(_messageFor(error));
    }
  }

  String _messageFor(DioException error) {
    final payload = error.response?.data;
    if (payload is Map<String, dynamic> && payload['detail'] != null) {
      return payload['detail'].toString();
    }
    return error.message ?? 'Network request failed.';
  }
}
